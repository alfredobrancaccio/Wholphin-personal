package com.github.damontecres.wholphin.util

import timber.log.Timber
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * ISO 639-2/B bibliographic codes that differ from the terminology codes used by [Locale].
 */
private val bibliographicToIso2 =
    mapOf(
        "alb" to "sq",
        "arm" to "hy",
        "baq" to "eu",
        "bur" to "my",
        "chi" to "zh",
        "cze" to "cs",
        "dut" to "nl",
        "fre" to "fr",
        "geo" to "ka",
        "ger" to "de",
        "gre" to "el",
        "ice" to "is",
        "mac" to "mk",
        "mao" to "mi",
        "may" to "ms",
        "per" to "fa",
        "rum" to "ro",
        "slo" to "sk",
        "tib" to "bo",
        "wel" to "cy",
    )

/** Other codes & names in use, besides those of [LANGUAGE_TABLE] */
private val otherCodes =
    mapOf(
        "iw" to "he",
        "in" to "id",
        "ji" to "yi",
        "jw" to "jv",
        "pob" to "pt",
        "cmn" to "zh",
        "fil" to "tl",
        "scc" to "sr",
        "scr" to "hr",
    )

private val otherNames =
    mapOf(
        "bengali" to "bn",
        "brasiliano" to "pt",
        "brazilian" to "pt",
        "brazilian portuguese" to "pt",
        "castellano" to "es",
        "castigliano" to "es",
        "castilian" to "es",
        "farsi" to "fa",
        "fiammingo" to "nl",
        "filipino" to "tl",
        "flemish" to "nl",
        "greek, modern" to "el",
        "mandarin" to "zh",
        "mandarino" to "zh",
        "modern greek" to "el",
        "panjabi" to "pa",
        "pushto" to "ps",
        "scottish gaelic" to "gd",
        "valencian" to "ca",
    )

private class Language(
    val iso2: String,
    val iso3: String,
    val english: String,
    val italian: String,
    val own: String,
) {
    val codes: List<String> =
        listOf(iso2, iso3) +
            (bibliographicToIso2 + otherCodes).filterValues { it == iso2 }.keys

    val names: List<String> = listOf(english, italian, own).filter { it.isNotEmpty() }
}

private val languages: Map<String, Language> by lazy {
    LANGUAGE_TABLE.lines().associate { line ->
        val (iso2, iso3, english, italian, own) = line.split('|')
        iso2 to Language(iso2, iso3, english, italian, own)
    }
}

/** Each code & name, in lower case, to the two letters of its language. A code wins over a name */
private val recognised: Map<String, String> by lazy {
    buildMap {
        languages.values.forEach { language -> language.codes.forEach { put(it, language.iso2) } }
        languages.values.forEach { language ->
            language.names.forEach { putIfAbsent(it.lowercase(Locale.ROOT), language.iso2) }
        }
        otherNames.forEach { (name, iso2) -> putIfAbsent(name, iso2) }
    }
}

/** The ways the server wrote each language, as met since the app started */
private val written = ConcurrentHashMap<String, Set<String>>()

/** So that [languageSpellings] knows them also where only one of them was chosen */
internal fun noteLanguages(codes: List<String>) {
    codes.forEach { code ->
        val key = canonicalLanguageKey(code) ?: return@forEach
        written.merge(key, setOf(code)) { a, b -> a + b }
    }
}

/**
 * [codes] & every other way to write their languages, to ask the server for all their titles, also
 * with a choice saved when they were apart
 */
fun languageSpellings(codes: List<String>): List<String> =
    codes
        .flatMap { code ->
            val key = canonicalLanguageKey(code)
            val language = languages[key]
            val known =
                language?.let { it.codes + it.names + it.names.map { name -> name.capitalized(Locale.ROOT) } }
            listOf(code) + known.orEmpty() + key?.let { written[it] }.orEmpty()
        }.distinct()

private fun String.capitalized(locale: Locale = Locale.getDefault()) = replaceFirstChar { it.titlecase(locale) }

/**
 * True when a media language code is missing or a placeholder such as undetermined.
 */
val String?.isUnknownLanguage: Boolean
    get() =
        this.isNullOrBlank() ||
            this.equals("unknown", true) ||
            this.equals("und", true) ||
            this.equals("undetermined", true) ||
            this.equals("mul", true) ||
            this.equals("zxx", true)

/**
 * Display name for a Jellyfin/media language code, including ISO 639-2, BCP 47 tags & names, in the
 * app's language with a capital. An unknown one stays as it is
 */
fun languageName(code: String?): String =
    if (code == null || code.equals("und", ignoreCase = true)) {
        "Unknown"
    } else {
        try {
            val key = canonicalLanguageKey(code)
            val language = languages[key]
            if (language != null) {
                val app = Locale.getDefault().language
                when {
                    app == "it" -> language.italian
                    app == "en" -> language.english
                    app == language.iso2 && language.own.isNotEmpty() -> language.own
                    else -> displayLanguageName(Locale.forLanguageTag(language.iso2)) ?: language.english
                }.capitalized()
            } else {
                displayLanguageName(localeForLanguageCode(code))?.capitalized() ?: code
            }
        } catch (ex: Exception) {
            Timber.w(ex, "Error in locale for '$code'")
            code
        }
    }

/**
 * Compare language codes after normalizing ISO 639-1, ISO 639-2, and BCP 47 tags.
 * `spa`, `es`, and `es-419` are treated as the same language.
 */
fun String?.sameLanguage(other: String?): Boolean {
    val left = canonicalLanguageKey(this) ?: return false
    val right = canonicalLanguageKey(other) ?: return false
    return left == right
}

/**
 * Wholphin-Personal: how much a track of this language is of the [preferred] one, to order a list:
 * the same code before an equivalent one, so `pt-BR` stays before `pt-PT`
 */
fun String?.languageRank(preferred: String): Int =
    when {
        this == null -> 0
        this == preferred -> 2
        sameLanguage(preferred) -> 1
        else -> 0
    }

private val SPACES = Regex("\\s+")
private val ADDITIONS = Regex("\\s*([(\\[;]| - ).*")
private val TAG = Regex("[a-z]{2,3}([-_][a-z0-9]{2,8})+")

/**
 * Canonical ISO 639-1 key when the language is recognised, by code or name whatever the case, spaces,
 * country or brackets. Otherwise the code as written, in lower case
 */
internal fun canonicalLanguageKey(code: String?): String? {
    if (code.isUnknownLanguage) return null
    val text = code!!.trim().replace(SPACES, " ").lowercase(Locale.ROOT)
    recognised[text]?.let { return it }
    val bare = text.replace(ADDITIONS, "").trim()
    recognised[bare]?.let { return it }
    val head = bare.substringBefore('-').substringBefore('_').trim()
    recognised[head]?.let { return it }
    return if (TAG.matches(bare)) head else bare.ifEmpty { text }
}

internal fun localeForLanguageCode(code: String): Locale {
    val tag = code.trim().replace('_', '-')
    val locale = Locale.forLanguageTag(tag)
    if (locale.language.isNotBlank()) {
        return locale
    }
    val language = tag.substringBefore('-')
    return Locale.forLanguageTag(language).takeIf { it.language.isNotBlank() } ?: locale
}

private fun displayLanguageName(locale: Locale): String? {
    val display = locale.displayLanguage
    return display.takeIf {
        it.isNotBlank() &&
            !it.equals(locale.language, ignoreCase = true) &&
            !it.equals(locale.toLanguageTag(), ignoreCase = true)
    }
}
