package com.github.damontecres.wholphin.util

/*
 * Wholphin-Personal: takes tokens, API keys & passwords out of a text before it is logged or sent in a
 * report. Addresses, intents & errors stay readable
 */

private const val HIDDEN = "***"

/** `api_key`, `ApiKey`, `X-Api-Key`, `AccessToken`, `password`, `Pw`, the cookie of Seerr */
private const val SECRET_NAME = """(?:api[_-]?key|[\w-]*token|password|passwd|pwd|(?<![a-z])pw|secret|connect\.sid)"""

private val rules =
    listOf(
        // "AccessToken":"…", Token="…", also inside a JSON string, where the quotes are escaped
        Regex("""(?i)($SECRET_NAME(?:\\*["'])?\s*[:=]\s*\\*(["']))(?:(?!\\*\2).)+"""),
        // api_key=…, password: …
        Regex("""(?i)($SECRET_NAME\s*(?:[=:]|%3D)\s*)(?!\\*["'])[^\s"'&,;}\])\\]+"""),
        // Authorization: Bearer …
        Regex("""(?i)(\bbearer\s+|\bauthorization\\*["']?\s*[:=]\s*\\*["']?basic\s+)[A-Za-z0-9._~+/=-]{8,}"""),
    )

/** http://name:password@host */
private val inAddress = Regex("""(?i)(\b[a-z][a-z0-9+.-]*://)[^/\s"'?#]*@""")

fun redact(text: String): String =
    rules.fold(inAddress.replace(text) { "${it.groupValues[1]}$HIDDEN@" }) { result, rule ->
        rule.replace(result) { "${it.groupValues[1]}$HIDDEN" }
    }
