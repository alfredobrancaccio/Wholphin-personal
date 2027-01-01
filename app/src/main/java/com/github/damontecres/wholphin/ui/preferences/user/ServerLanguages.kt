package com.github.damontecres.wholphin.ui.preferences.user

/*
 * Wholphin-Personal: the languages of the server, which names them in English, in the app's language
 */

import com.github.damontecres.wholphin.util.languageName
import com.github.damontecres.wholphin.util.languageSpellings
import org.jellyfin.sdk.model.api.CultureDto
import java.text.Collator
import java.util.Locale

private fun cultureName(culture: CultureDto): String {
    val code = culture.threeLetterIsoLanguageName!!
    val name = languageName(code)
    // What we cannot name stays as the server says it
    if (name == code) return culture.displayName
    // A variant the server keeps apart, as Brazilian Portuguese
    val tag = culture.twoLetterIsoLanguageName.orEmpty().replace('_', '-')
    val variant =
        if ('-' in tag) {
            Locale.forLanguageTag(tag).displayCountry.ifBlank { tag.substringAfter('-') }
        } else {
            culture.displayName.substringAfter('(', "").substringBeforeLast(')')
        }
    return if (variant.isBlank()) name else "$name ($variant)"
}

/** In the server's order, each name once */
internal fun preferredLanguages(cultures: List<CultureDto>): List<PreferredLanguageType.Language> =
    cultures
        .filter { !it.threeLetterIsoLanguageName.isNullOrBlank() }
        .map { culture ->
            val code = culture.threeLetterIsoLanguageName!!
            val terms =
                listOfNotNull(culture.name, culture.displayName, culture.twoLetterIsoLanguageName) +
                    culture.threeLetterIsoLanguageNames +
                    languageSpellings(listOf(code))
            PreferredLanguageType.Language(code, cultureName(culture), terms.distinct())
        }.distinctBy { it.name.lowercase() }

internal fun List<PreferredLanguageType.Language>.inOrder(): List<PreferredLanguageType.Language> {
    val order = Collator.getInstance()
    return sortedWith { a, b -> order.compare(a.name, b.name) }
}

/** Those found by [query], in any of their names or codes, those starting with it first */
internal fun List<PreferredLanguageType>.languagesMatching(query: String): List<PreferredLanguageType.Language> {
    val wanted = query.trim().lowercase()
    return filterIsInstance<PreferredLanguageType.Language>()
        .filter { language -> (language.terms + language.name + language.iso).any { it.lowercase().contains(wanted) } }
        .sortedByDescending { language ->
            (language.terms + language.name).any { it.lowercase().startsWith(wanted) }
        }
}
