package com.github.damontecres.wholphin.util

/*
 * Wholphin-Personal: takes tokens, API keys & passwords out of a text before it is logged or sent in a
 * report. Addresses, intents & errors stay readable
 */

private const val HIDDEN = "***"

/** `api_key`, `ApiKey`, `X-Api-Key`, `AccessToken`, `password`, `Pw`, the cookie of Seerr */
private const val SECRET_NAME = """(?:api[_-]?key|token|password|passwd|pwd|(?<![a-z])pw|secret|connect\.sid)"""

private val rules =
    listOf(
        // "AccessToken":"…", Token="…", also inside a JSON string, where the quotes are escaped
        Regex("""(?i)($SECRET_NAME(?:\\*["'])?\s*[:=]\s*\\*(["'])).+?(?=\\*\2)"""),
        // api_key=…, password: …
        Regex("""(?i)($SECRET_NAME\s*(?:[=:]|%3D)\s*)(?!\\*["'])[^\s"'&,;}\])\\]+"""),
        // Authorization: Bearer …
        Regex("""(?i)(\bbearer\s+|\bauthorization\\*["']?\s*[:=]\s*\\*["']?basic\s+)[A-Za-z0-9._~+/=-]{8,}"""),
    )

/** http://name:password@host */
private val inAddress = Regex("""(://)[^/\s"'?#]*@""")

/** Without any of these there is nothing for the [rules] to do, & most lines have none */
private val hints = listOf("key", "token", "passw", "pwd", "pw", "secret", "connect.sid", "bearer", "basic")

fun redact(text: String): String {
    val addresses = if ("://" in text) inAddress.replace(text) { "${it.groupValues[1]}$HIDDEN@" } else text
    // Far quicker than the rules
    val lower = addresses.lowercase()
    if (hints.none { it in lower }) return addresses
    return rules.fold(addresses) { result, rule -> rule.replace(result) { "${it.groupValues[1]}$HIDDEN" } }
}
