package com.github.damontecres.wholphin.services

/*
 * Wholphin-Personal: the one rule which says whether subtitles are only the forced ones. The mark of
 * the file, or what the title or the name of an external file says. Without any of them they are full
 */

import org.jellyfin.sdk.model.api.MediaStream
import org.jellyfin.sdk.model.api.MediaStreamType
import java.text.Normalizer
import java.util.Locale

/** Whole words, after [words]: no abbreviation which may mean something else */
private val FORCED =
    listOf(
        "forced",
        "forzato",
        "forzati",
        "forzata",
        "forzate",
        "force",
        "forces",
        "forcee",
        "forcees",
        "forzado",
        "forzados",
        "forzada",
        "forzadas",
        "forcado",
        "forcados",
        "forcada",
        "forcadas",
        "erzwungen",
        "erzwungene",
        "geforceerd",
        "gedwongen",
        "wymuszone",
        "vynucene",
        "tvingad",
        "tvungen",
        "pakotettu",
        "zorunlu",
        "принудительные",
        "форсированные",
        "foreign parts",
        "signs",
        "cartelli",
    ).map { words(it) }

/** Without spaces between the words, these are looked for inside */
private val FORCED_CJK = listOf("强制", "強制")

private val NOT_FORCED =
    listOf(
        "full",
        "complete",
        "complet",
        "completo",
        "completa",
        "completi",
        "integrale",
        "integrali",
        "dialogue",
        "dialogues",
        "dialog",
        "unforced",
        "non forced",
        "not forced",
        "non forzato",
        "non forzati",
    ).map { words(it) }

/** In lower case, without accents, split at whatever is not a letter or a digit */
private fun words(text: String): List<String> =
    Normalizer
        .normalize(text, Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .lowercase(Locale.ROOT)
        .split(Regex("[^\\p{L}\\p{N}]+"))
        .filter { it.isNotEmpty() }

private fun List<String>.says(phrases: List<List<String>>) = phrases.any { java.util.Collections.indexOfSubList(this, it) >= 0 }

private fun List<String>.saysForced() = says(FORCED) || any { word -> FORCED_CJK.any { it in word } }

/**
 * The parts of an external file's name which may be about its tracks: the last two, never the first. A
 * part counts only if it is all about them, as the name of the video may have any word
 */
private fun fileMarks(path: String?): List<List<String>> {
    val parts =
        path
            ?.substringAfterLast('/')
            ?.substringAfterLast('\\')
            ?.substringBeforeLast('.')
            ?.split('.')
            ?: return emptyList()
    val extra = setOf("sdh", "default", "foreign", "parts", "songs")
    val known = (FORCED + NOT_FORCED).flatten().toSet() + extra
    return parts
        .drop(1)
        .takeLast(2)
        .map { words(it) }
        // Short words are language codes, CC or "and"
        .filter { part -> part.all { word -> word in known || word.length <= 3 || FORCED_CJK.any { it in word } } }
}

/** The mark of the file always wins. For what is not a subtitle it is all there is */
val MediaStream.isForcedSubtitle: Boolean
    get() {
        if (isForced) return true
        if (type != MediaStreamType.SUBTITLE) return false
        val texts =
            buildList {
                (title ?: displayTitle)?.let { add(words(it)) }
                if (isExternal) addAll(fileMarks(path))
            }
        return texts.none { it.says(NOT_FORCED) } && texts.any { it.saysForced() }
    }
