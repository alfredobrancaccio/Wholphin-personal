package com.github.damontecres.wholphin.preferences

import org.junit.Assert
import org.junit.Test

class AutoPlayNextPreferenceTest {
    private val pref = AppPreference.AutoPlayNextUp

    private fun prefs(
        autoPlay: Boolean,
        movies: Boolean = false,
    ): AppPreferences =
        AppPreferences.getDefaultInstance().updatePlaybackPreferences {
            autoPlayNext = autoPlay
            autoPlayNextMovies = movies
        }

    @Test
    fun `Previously saved preferences map to the same behavior`() {
        // Existing users never had the movies flag set
        Assert.assertEquals(1, pref.getter(prefs(autoPlay = true)))
        Assert.assertEquals(0, pref.getter(prefs(autoPlay = false)))
    }

    @Test
    fun `New installations default to next movie shown but asking before playing`() {
        val defaults = AppPreferencesSerializer().defaultValue.playbackPreferences
        Assert.assertFalse(defaults.autoPlayNext)
        Assert.assertFalse(defaults.autoPlayNextMovies)
        Assert.assertTrue(defaults.movieCollectionNextUp)
        Assert.assertEquals(ShowNextUpWhen.AUTOMATIC, defaults.showNextUpWhen)
    }

    @Test
    fun `Disabled wins over the movies flag`() {
        Assert.assertEquals(0, pref.getter(prefs(autoPlay = false, movies = true)))
    }

    @Test
    fun `Selecting each mode updates both flags`() {
        val base = prefs(autoPlay = false)
        pref.setter(base, 1).playbackPreferences.also {
            Assert.assertTrue(it.autoPlayNext)
            Assert.assertFalse(it.autoPlayNextMovies)
        }
        pref.setter(base, 2).playbackPreferences.also {
            Assert.assertTrue(it.autoPlayNext)
            Assert.assertTrue(it.autoPlayNextMovies)
        }
        pref.setter(prefs(autoPlay = true, movies = true), 0).playbackPreferences.also {
            Assert.assertFalse(it.autoPlayNext)
            Assert.assertFalse(it.autoPlayNextMovies)
        }
    }
}
