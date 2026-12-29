package com.github.damontecres.wholphin.preferences

import org.junit.Assert
import org.junit.Test

class SkipRecapPreferenceTest {
    private val pref = AppPreference.SkipRecaps

    @Test
    fun `The three old choices are saved as before`() {
        listOf(
            SkipSegmentBehavior.IGNORE to SkipRecapChoice.IGNORE,
            SkipSegmentBehavior.AUTO_SKIP to SkipRecapChoice.AUTO_SKIP,
            SkipSegmentBehavior.ASK_TO_SKIP to SkipRecapChoice.ASK,
        ).forEach { (saved, choice) ->
            val prefs = AppPreferences.getDefaultInstance().updatePlaybackPreferences { skipRecaps = saved }
            Assert.assertEquals(choice, pref.getter(prefs))
            val written = pref.setter(prefs, choice).playbackPreferences
            Assert.assertEquals(saved, written.skipRecaps)
            Assert.assertFalse(written.skipRecapWhenContinuing)
        }
    }

    @Test
    fun `The fourth choice asks, with a flag which the others clear`() {
        val prefs = pref.setter(AppPreferences.getDefaultInstance(), SkipRecapChoice.WHEN_CONTINUING)
        Assert.assertEquals(SkipSegmentBehavior.ASK_TO_SKIP, prefs.playbackPreferences.skipRecaps)
        Assert.assertEquals(SkipRecapChoice.WHEN_CONTINUING, pref.getter(prefs))
        Assert.assertEquals(SkipRecapChoice.ASK, pref.getter(pref.setter(prefs, SkipRecapChoice.ASK)))
        Assert.assertEquals(SkipRecapChoice.IGNORE, pref.getter(AppPreferencesSerializer().defaultValue))
    }

    @Test
    fun `Every choice has its place in the list`() {
        SkipRecapChoice.entries.forEach {
            Assert.assertEquals(it, pref.indexToValue(pref.valueToIndex(it)))
        }
    }
}
