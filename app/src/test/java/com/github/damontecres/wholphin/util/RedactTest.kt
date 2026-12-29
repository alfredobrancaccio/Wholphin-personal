package com.github.damontecres.wholphin.util

import org.junit.Assert.assertEquals
import org.junit.Test

class RedactTest {
    private fun check(
        before: String,
        after: String,
    ) = assertEquals(before, after, redact(before))

    @Test
    fun addresses() {
        check("GET http://host/Items?api_key=abc123&limit=5", "GET http://host/Items?api_key=***&limit=5")
        check("http://host/v?ApiKey=abc123", "http://host/v?ApiKey=***")
        check("http://host/v?static=true&access_token=a.b-c", "http://host/v?static=true&access_token=***")
        check("https://anna:segreta@host:8096/path", "https://***@host:8096/path")
    }

    @Test
    fun intentsAndObjects() {
        check("Bundle[{itemId=12, token=abc123, userId=7}]", "Bundle[{itemId=12, token=***, userId=7}]")
        check("Login(username=anna, password=segreta)", "Login(username=anna, password=***)")
        check("wholphin://playback?pw=segreta", "wholphin://playback?pw=***")
    }

    @Test
    fun errorsHeadersAndJson() {
        check("""{"Username":"anna","Pw":"una frase, lunga"}""", """{"Username":"anna","Pw":"***"}""")
        check("""{"AccessToken": "abc123"}""", """{"AccessToken": "***"}""")
        check("""{\"AccessToken\":\"abc123\"}""", """{\"AccessToken\":\"***\"}""")
        check("""MediaBrowser Client="Wholphin", Token="abc123"""", """MediaBrowser Client="Wholphin", Token="***"""")
        check("Authorization: Bearer abcdef123456", "Authorization: Bearer ***")
        check("X-Emby-Token: abc123", "X-Emby-Token: ***")
        check("Cookie: connect.sid=s%3Aabc", "Cookie: connect.sid=***")
    }

    @Test
    fun theRestStaysAsItIs() {
        listOf(
            "Changes tracks audio=1, subtitle=3",
            "http://host:8096/Items/12/Images/Primary?maxWidth=300",
            "Error loading image: keyframes=12 for basic information",
            "Intent { act=android.intent.action.VIEW dat=wholphin://play flg=0x10000000 }",
        ).forEach { check(it, it) }
    }

    /** Every line of the log goes through it, some of them very long */
    @Test(timeout = 5_000)
    fun longLinesAreQuick() {
        val long = "a".repeat(200_000) + " x-".repeat(20_000) + "://".repeat(5_000)
        assertEquals(long, redact(long))
        assertEquals("$long token=***", redact("$long token=abc"))
        assertEquals("password=\"***\"", redact("password=\"" + "p".repeat(100_000) + "\""))
    }
}
