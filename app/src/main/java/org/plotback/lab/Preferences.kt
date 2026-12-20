package org.plotback.lab

enum class TextScale(val factor: Float) { STANDARD(1f), LARGE(1.15f), EXTRA(1.3f) }

/** Optional starting points. They only set ordinary settings, never assume a disability, and can be undone. */
internal enum class Profile { STANDARD, READER, LOW_VISION, CONTRAST, QUIET }

/** Every setting a starting point may change, so one tap can be undone exactly. */
internal data class SettingsSnapshot(
    val appearance: Appearance, val highContrast: Boolean, val reduceMotion: Boolean, val quiet: Boolean,
    val touchCues: Boolean, val slowSpeech: Boolean, val announceCycles: Boolean, val slowTones: Boolean, val textScale: TextScale
)

internal fun LabModel.snapshotSettings() = SettingsSnapshot(appearance, highContrast, reduceMotion, quiet, touchCues,
    slowSpeech, announceCycles, slowTones, textScale)

internal fun LabModel.restoreSettings(s: SettingsSnapshot) {
    appearance = s.appearance; highContrast = s.highContrast; reduceMotion = s.reduceMotion; quiet = s.quiet
    touchCues = s.touchCues; slowSpeech = s.slowSpeech; announceCycles = s.announceCycles; slowTones = s.slowTones
    textScale = s.textScale
}

internal val DEFAULT_SETTINGS = SettingsSnapshot(Appearance.SYSTEM, true, false, false, false, false, false, false, TextScale.STANDARD)

internal fun LabModel.applyProfile(p: Profile) {
    restoreSettings(when (p) {
        Profile.STANDARD -> DEFAULT_SETTINGS
        // Spoken output stays on; touch cues help confirm; fewer automatic announcements while TalkBack is reading.
        Profile.READER -> DEFAULT_SETTINGS.copy(touchCues = true, reduceMotion = true, announceCycles = false)
        Profile.LOW_VISION -> DEFAULT_SETTINGS.copy(highContrast = true, textScale = TextScale.EXTRA, reduceMotion = true)
        Profile.CONTRAST -> DEFAULT_SETTINGS.copy(highContrast = true, appearance = Appearance.NIGHT)
        Profile.QUIET -> DEFAULT_SETTINGS.copy(quiet = true, touchCues = true, reduceMotion = true)
    })
}
