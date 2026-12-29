package com.github.damontecres.wholphin.preferences

/**
 * Wholphin-Personal: the choices of "Skip recaps", in the order they are shown
 *
 * @property behavior what is saved in `skip_recaps`
 */
enum class SkipRecapChoice(
    val behavior: SkipSegmentBehavior,
) {
    IGNORE(SkipSegmentBehavior.IGNORE),
    AUTO_SKIP(SkipSegmentBehavior.AUTO_SKIP),
    ASK(SkipSegmentBehavior.ASK_TO_SKIP),
    WHEN_CONTINUING(SkipSegmentBehavior.ASK_TO_SKIP),
    ;

    companion object {
        fun of(prefs: PlaybackPreferences): SkipRecapChoice =
            when (prefs.skipRecaps) {
                SkipSegmentBehavior.AUTO_SKIP -> AUTO_SKIP
                SkipSegmentBehavior.ASK_TO_SKIP -> if (prefs.skipRecapWhenContinuing) WHEN_CONTINUING else ASK
                else -> IGNORE
            }
    }
}
