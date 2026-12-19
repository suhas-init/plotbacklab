package org.plotback.lab

import androidx.compose.runtime.*
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Candidate
import com.google.mlkit.genai.prompt.Generation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

internal suspend fun explain(note: LabNote): String? = withTimeoutOrNull(25_000) {
    val client = Generation.getClient()
    try {
        if (client.checkStatus() != FeatureStatus.AVAILABLE) return@withTimeoutOrNull null
        val prompt = """
            Explain this lab note to a student in one or two short English sentences.
            Use only facts in the note. Keep the units and numbers. Give no new measurements.
            Question: ${note.question}
            Note: ${note.passage}
        """.trimIndent()
        val candidate = client.generateContent(prompt).candidates.firstOrNull()
        candidate?.takeIf { it.finishReason == Candidate.FinishReason.STOP }
            ?.text?.trim()?.takeIf { it.isNotEmpty() && it.length <= 600 }
    } finally {
        client.close()
    }
}

@Composable
internal fun LocalExplanation(note: LabNote, audio: LabAudio, quiet: Boolean) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }
    val output = result
    if (output != null) {
        Label("Generated on device · Gemini Nano")
        Notice(output)
        Action("Read explanation", false, !quiet) { audio.read(output) }
        return
    }
    if (failed) Notice("Local explanation unavailable. The source above is available offline.")
    Action(if (busy) "Checking local model…" else "Explain with on-device model", false, !busy) {
        audio.stop()
        busy = true
        failed = false
        scope.launch {
            try {
                result = explain(note)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (_: Exception) {
                result = null
            } finally {
                failed = result == null
                busy = false
            }
        }
    }
}
