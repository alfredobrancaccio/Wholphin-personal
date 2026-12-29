package com.github.damontecres.wholphin.preferences

import org.junit.Assert
import org.junit.Test

class ReduceVideoMemoryPreferenceTest {
    @Test
    fun `Off for new installations and for preferences saved without the field`() {
        val pref = AppPreference.ReduceVideoMemory
        Assert.assertFalse(pref.defaultValue)
        Assert.assertFalse(pref.getter(AppPreferencesSerializer().defaultValue))
        // What was saved before has no field 100
        val saved =
            AppPreferences
                .getDefaultInstance()
                .updatePlaybackOverrides { decodeAv1 = true }
                .toByteArray()
        Assert.assertFalse(pref.getter(AppPreferences.parseFrom(saved)))
        Assert.assertTrue(pref.getter(pref.setter(AppPreferences.parseFrom(saved), true)))
    }
}
