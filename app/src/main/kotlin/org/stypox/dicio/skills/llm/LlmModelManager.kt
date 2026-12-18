package org.stypox.dicio.skills.llm

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.stypox.dicio.ui.util.Progress
import org.stypox.dicio.util.FileToDownload
import org.stypox.dicio.util.downloadBinaryFilesWithPartial
import java.io.File
import java.io.IOException

/**
 * Keeps the small language model that runs on the phone: download, import from a file, delete,
 * and text generation through MediaPipe LLM Inference. Nothing is sent to the internet when
 * generating; the network is used only to download the model file once.
 */
object LlmModelManager {
    private const val TAG = "LlmModelManager"
    private const val PREFS = "skill_llm"
    private const val KEY_MODEL_NAME = "model_name"
    private const val MODEL_DIR = "llm"
    private const val MODEL_FILE = "model.task"
    private const val MAX_TOKENS = 1024
    private const val IDLE_CLOSE_MS = 3 * 60 * 1000L

    /** Checked against the AI Edge Gallery model list: 1.6 GB, runs on the CPU, good Italian. */
    const val DOWNLOAD_NAME = "Qwen2.5-1.5B-Instruct_multi-prefill-seq_q8_ekv1280.task"
    const val DOWNLOAD_URL =
        "https://huggingface.co/litert-community/Qwen2.5-1.5B-Instruct/resolve/main/$DOWNLOAD_NAME"
    const val DOWNLOAD_SIZE_BYTES = 1_625_493_432L

    sealed interface State {
        data object NotInstalled : State
        data class Downloading(val progress: Progress) : State
        data object Importing : State
        data class Installed(val name: String, val sizeBytes: Long) : State
        data class Failed(val message: String) : State
    }

    private val _state = MutableStateFlow<State?>(null)
    val state: StateFlow<State?> = _state

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val httpClient by lazy { OkHttpClient() }
    private var workJob: Job? = null

    private val inferenceMutex = Mutex()
    private var inference: LlmInference? = null
    private var closeJob: Job? = null

    private fun modelFile(context: Context) =
        File(File(context.filesDir, MODEL_DIR), MODEL_FILE)

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun modelName(context: Context): String =
        prefs(context).getString(KEY_MODEL_NAME, null) ?: DOWNLOAD_NAME

    fun isInstalled(context: Context): Boolean = modelFile(context).isFile

    /** Reads the state from disk, unless a download or an import is running. */
    fun refresh(context: Context) {
        if (workJob?.isActive == true) return
        val file = modelFile(context)
        _state.value = if (file.isFile) {
            State.Installed(modelName(context), file.length())
        } else {
            State.NotInstalled
        }
    }

    fun download(context: Context) {
        val appContext = context.applicationContext
        startWork(appContext) {
            _state.value = State.Downloading(Progress.UNKNOWN)
            val target = modelFile(appContext)
            target.parentFile?.mkdirs()
            downloadBinaryFilesWithPartial(
                urlsFiles = listOf(FileToDownload(DOWNLOAD_URL, target)),
                httpClient = httpClient,
                cacheDir = appContext.cacheDir,
            ) { progress -> _state.value = State.Downloading(progress) }
            setModelName(appContext, DOWNLOAD_NAME)
        }
    }

    /** Copies a `.task` file chosen by the user (for example Gemma, downloaded from a browser). */
    fun import(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        startWork(appContext) {
            _state.value = State.Importing
            val name = displayName(appContext, uri) ?: "imported.task"
            val target = modelFile(appContext)
            target.parentFile?.mkdirs()
            val partial = File(target.parentFile, "$MODEL_FILE.part")
            val input = appContext.contentResolver.openInputStream(uri)
                ?: throw IOException("Cannot open $uri")
            input.use { inStream -> partial.outputStream().use { inStream.copyTo(it) } }
            target.delete()
            File(target.parentFile, target.name + ".url.txt").delete()
            if (!partial.renameTo(target)) throw IOException("Cannot move the imported file")
            setModelName(appContext, name)
        }
    }

    fun cancel(context: Context) {
        workJob?.cancel()
        workJob = null
        refresh(context)
    }

    fun delete(context: Context) {
        val appContext = context.applicationContext
        workJob?.cancel()
        scope.launch {
            inferenceMutex.withLock { closeInference() }
            modelFile(appContext).parentFile?.listFiles()?.forEach { it.delete() }
            prefs(appContext).edit().remove(KEY_MODEL_NAME).apply()
            refresh(appContext)
        }
    }

    private fun startWork(context: Context, work: suspend () -> Unit) {
        if (workJob?.isActive == true) return
        workJob = scope.launch {
            try {
                inferenceMutex.withLock { closeInference() }
                work()
                workJob = null
                refresh(context)
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                Log.e(TAG, "Model download or import failed", t)
                workJob = null
                _state.value = State.Failed(t.message ?: t.javaClass.simpleName)
            }
        }
    }

    private fun setModelName(context: Context, name: String) {
        prefs(context).edit().putString(KEY_MODEL_NAME, name).apply()
    }

    private fun displayName(context: Context, uri: Uri): String? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }

    /**
     * Runs the model on [prompt]. The model stays loaded for a few minutes after the last
     * question, so that follow-up questions are faster, then it is closed to free the memory.
     */
    suspend fun generate(context: Context, prompt: String): String =
        withContext(Dispatchers.Default) {
            inferenceMutex.withLock {
                closeJob?.cancel()
                val llm = inference ?: LlmInference.createFromOptions(
                    context.applicationContext,
                    LlmInference.LlmInferenceOptions.builder()
                        .setModelPath(modelFile(context).absolutePath)
                        .setMaxTokens(MAX_TOKENS)
                        .build()
                ).also { inference = it }

                try {
                    llm.generateResponse(prompt)
                } finally {
                    closeJob = scope.launch {
                        delay(IDLE_CLOSE_MS)
                        inferenceMutex.withLock { closeInference() }
                    }
                }
            }
        }

    private fun closeInference() {
        try {
            inference?.close()
        } catch (t: Throwable) {
            Log.w(TAG, "Could not close the language model", t)
        }
        inference = null
    }
}
