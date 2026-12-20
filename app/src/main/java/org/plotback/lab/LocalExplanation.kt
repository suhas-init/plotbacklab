package org.plotback.lab

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.plotback.lab.tutor.*

/**
 * Optional on-device paraphrase of the sourced answer. Starts only on an explicit tap, is cancelled when the
 * question, lab or screen changes, and shows nothing unless the validator accepts the text.
 */
@Composable
internal fun ExplainControl(context: GroundedContext, model: LocalModel, audio: LabAudio, quiet: Boolean) {
    val scope = rememberCoroutineScope()
    var running by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<Explanation?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) { job?.cancel(); running = false }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer); job?.cancel() }
    }
    when (val r = result) {
        is Explanation.Generated -> {
            Label("Generated on device · ${r.model}")
            Notice(r.text)
            Notice("Sources: " + r.sources.joinToString("; ") { it.citation })
            Action("Read explanation", false, !quiet) { audio.read(r.text + " Generated on device. Source. " + r.sources.first().citation) }
            return
        }
        is Explanation.Fallback -> Notice(r.reason.message)
        null -> Unit
    }
    Action(if (running) "Cancel explanation" else "Explain with on-device model", false) {
        if (running) {
            job?.cancel()
            running = false
            result = null
            return@Action
        }
        audio.stop()
        running = true
        result = null
        job = scope.launch {
            try {
                result = GroundedExplainer(model).explain(context)
            } catch (cancel: CancellationException) {
                throw cancel
            } finally {
                running = false
            }
        }
    }
}
