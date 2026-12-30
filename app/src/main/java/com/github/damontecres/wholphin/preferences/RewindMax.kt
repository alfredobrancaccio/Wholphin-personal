package com.github.damontecres.wholphin.preferences

/*
 * Wholphin-Personal: the longest step back which turns the subtitles on. The values offered follow
 * the "skip back" setting, as nothing shorter than one of those would ever apply. The setting goes
 * along their places; what is saved is the seconds, kept when "skip back" changes
 */

import kotlin.math.abs

private const val DEFAULT_SECONDS = 60
private const val DEFAULT_SKIP_SECONDS = 10
private const val LONGEST_SECONDS = 300
private const val EVERY_MULTIPLE_FROM = 20

/** The most values there may be, with a skip back of 5 seconds */
internal const val REWIND_MAX_LAST = 16L

/**
 * Only exact multiples of one skip back, up to 5:00. Up to one minute aiming at every 5 seconds
 * until 0:30 & every 10 after; beyond, every multiple with a skip of 20 seconds or more, half minutes
 * with a shorter one. Seconds, shortest first
 */
fun rewindMaxChoices(skipBackMs: Long): List<Int> {
    val skip = (skipBackMs / 1000).toInt().takeIf { it > 0 } ?: DEFAULT_SKIP_SECONDS

    // The first multiple of the skip which is at least as long
    fun atLeast(seconds: Int) = (seconds + skip - 1) / skip * skip
    val choices = mutableListOf<Int>()
    var next = skip
    while (next <= minOf(DEFAULT_SECONDS, LONGEST_SECONDS)) {
        choices += next
        next += atLeast(if (next < 30) 5 else 10)
    }
    // Beyond one minute: every multiple from 20 seconds up, else on half minutes
    val step = if (skip >= EVERY_MULTIPLE_FROM) skip else skip * 30 / gcd(skip, 30)
    next = (DEFAULT_SECONDS / step + 1) * step
    if (skip >= EVERY_MULTIPLE_FROM) next = choices.lastOrNull()?.plus(skip) ?: skip
    while (next <= LONGEST_SECONDS) {
        choices += next
        next += step
    }
    return choices.ifEmpty { listOf(skip) }
}

private fun gcd(
    a: Int,
    b: Int,
): Int = if (b == 0) a else gcd(b, a % b)

/** The place of the value nearest to the saved one, or to one minute if nothing was saved */
fun rewindMaxPlace(
    saved: Int,
    skipBackMs: Long,
): Int {
    val choices = rewindMaxChoices(skipBackMs)
    val wanted = if (saved > 0) saved else DEFAULT_SECONDS
    return choices.indices.minBy { abs(choices[it] - wanted) }
}

/** The one in force */
fun rewindMaxSeconds(
    saved: Int,
    skipBackMs: Long,
): Int = rewindMaxChoices(skipBackMs)[rewindMaxPlace(saved, skipBackMs)]

/** "1:00" */
fun rewindMaxLabel(seconds: Int): String = "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"

/** The setting with the values as words, which depend on "skip back" */
fun subtitlesOnRewindMax(skipBackMs: Long): AppSliderPreference<AppPreferences> {
    val choices = rewindMaxChoices(skipBackMs)
    return AppPreference.SubtitlesOnRewindMax.withValues(choices.lastIndex.toLong()) { place ->
        place?.let { rewindMaxLabel(choices[it.toInt().coerceIn(choices.indices)]) }
    }
}
