package com.agle.app.proof

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import java.io.File

data class ProofFile(
    val name: String,
    val path: String,
    val isVideo: Boolean,
    val time: Long,
    val caseId: String
)

/** What the proof screen shows: is a capture session running, is it recording, and the saved files. */
object ProofState {
    val active = mutableStateOf(false)
    val recording = mutableStateOf(false)
    val files = mutableStateListOf<ProofFile>()

    private val main = Handler(Looper.getMainLooper())

    fun setActive(isActive: Boolean, isRecording: Boolean) {
        main.post {
            active.value = isActive
            recording.value = isRecording
        }
    }

    /** Proof files live in the app's private folder. Other apps cannot read them. */
    fun dir(context: Context): File = File(context.filesDir, "proof").apply { mkdirs() }

    fun refresh(context: Context) {
        val list = (dir(context).listFiles() ?: emptyArray())
            .filter { it.isFile }
            .sortedByDescending { it.lastModified() }
            .map { f ->
                ProofFile(
                    name = f.name,
                    path = f.absolutePath,
                    isVideo = f.name.endsWith(".mp4"),
                    time = f.lastModified(),
                    caseId = f.name.substringBefore('_')
                )
            }
        main.post {
            files.clear()
            files.addAll(list)
        }
    }
}
