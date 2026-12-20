package org.plotback.lab

import android.view.HapticFeedbackConstants
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal enum class Cue(val en: String, val hi: String, vararg val gaps: Long) {
    SELECT("Selection", "चयन"), CONFIRM("Confirmed", "पुष्टि", 100),
    SAVED("Reading saved", "माप सहेजा", 260), WARNING("Warning", "चेतावनी", 90, 90),
    END("Graph boundary", "ग्राफ़ की सीमा", 280, 280), LOST("Tracking lost", "ट्रैकिंग रुकी", 100, 100, 100),
    ERROR("Try again", "फिर कोशिश करें", 320, 90),
    DISCONNECTED("Connection lost", "संपर्क टूटा", 300, 120, 300),
    DONE("Complete", "पूर्ण", 100, 300)
}

internal val LocalCue = staticCompositionLocalOf<(Cue) -> Unit> { {} }

@Composable
internal fun rememberCues(enabled: Boolean): (Cue) -> Unit {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    var job by remember { mutableStateOf<Job?>(null) }
    androidx.lifecycle.compose.LifecycleResumeEffect(enabled) {
        onPauseOrDispose { job?.cancel() }
    }
    return remember(view, enabled) {
        { cue: Cue ->
            job?.cancel()
            if (enabled) job = scope.launch {
                // View feedback honours system haptic settings and needs no vibrator permission.
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                for (gap in cue.gaps) {
                    delay(gap)
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                }
            }
        }
    }
}
