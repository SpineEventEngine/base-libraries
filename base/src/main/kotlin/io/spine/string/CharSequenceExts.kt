/*
 * Copyright 2026 CodeMatters, Lda.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under
 * the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific language governing permissions
 * and limitations under the License.
 */

@file:JvmName("CharSequences")

package io.spine.string

/**
 * Tells if this sequence contains the given separator.
 */
public fun CharSequence.contains(s: Separator): Boolean =
    contains(s.value)

/**
 * Tells if this sequence contains any of the given characters.
 */
public fun CharSequence.containsAny(vararg char: Char): Boolean =
    char.any {
        contains(it)
    }

/**
 * Obtains all line separators found in this sequence.
 *
 * Keys of the returned map are indexes of the characters the separators occupy in this sequence.
 * Values are the separators themselves.
 */
public fun CharSequence.findLineSeparators(): Map<IntRange, Separator> {
    val allSeparators = Regex("\\R")
    val separators = allSeparators.findAll(this)
    val matchingSeparators = separators.mapNotNull { match ->
        Separator.findMatching(match.value)?.let { Pair(match.range, it) }
    }
    return matchingSeparators.toMap()
}

/**
 * Tells if this char sequence contains at least one line separator.
 */
public fun CharSequence.containsLineSeparators(): Boolean =
    !findLineSeparators().values.isEmpty()

/**
 * Tells if this char sequence contains at least one non-system line separator.
 */
public fun CharSequence.containsNonSystemLineSeparator(): Boolean {
    val found = findLineSeparators().values.any { !it.isSystem() }
    return found
}

/**
 * Finds all the line separators in this sequence and replaces them with escaped replacements
 * like "\r" or "\n", so that the separators become visible in logging or other
 * diagnostic output.
 *
 * @see CharSequence.revealLineSeparators
 */
public fun CharSequence.escapeLineSeparators(): String {
    val replacementFn: (s: Separator) -> String = Separator::escaped
    return doReplace(replacementFn)
}

/**
 * Finds all the line separators in this sequence and replaces them with escaped
 * replacements\ like "\r" or "\n" followed by the system line separator, so that
 * the separators become visible in logging or other diagnostic output.
 *
 * @see CharSequence.escapeLineSeparators
 */
public fun CharSequence.revealLineSeparators(): String {
    val replacementFn: (s: Separator) -> String = { it.escaped + Separator.nl() }
    return doReplace(replacementFn)
}

/**
 * Replaces line separators in this sequence taking the replacement text as the result
 * of the given function on a [Separator].
 *
 * If there are no separators in this sequence, returns [this]. Otherwise, the sequence is
 * copied in the chunks from separator to separator, replacing the separators with the values
 * obtained from [replacementFn].
 */
private fun CharSequence.doReplace(replacementFn: (s: Separator) -> String): String {
    val separators = findLineSeparators()
    val s = toString()
    if (separators.isEmpty()) {
        return s
    }
    return buildString {
        var prevEntry: Map.Entry<IntRange, Separator>? = null
        separators.forEach { entry ->
            val range = entry.key
            val separator = entry.value
            if (prevEntry == null) {
                append(s.substring(0, range.first))
            } else {
                append(s.substring(prevEntry.key.last + 1, range.first))
            }
            val replacement = replacementFn.invoke(separator)
            append(replacement)
            prevEntry = entry
        }
        val lastSeparatorEnd = prevEntry!!.key.last + 1
        if (lastSeparatorEnd < s.length) {
            append(s.substring(lastSeparatorEnd))
        }
    }
}

/**
 * The lowercase vowel letters that make a noun phrase take "an".
 */
private const val VOWELS = "aeiou"

/**
 * Obtains the English indefinite article for this noun phrase.
 *
 * The article is "an" if the phrase starts with a vowel letter, and "a" otherwise.
 * For example, it is "an" for "event reactor", and "a" for "process manager".
 * Anything before the first letter, such as a backtick or the `@` sign, is skipped,
 * so the article is "an" for "`@Assign` method" too. The case of the letter does not
 * matter. A phrase without letters takes "a".
 *
 * Like [String.pluralize], this function covers only the simple case of English grammar.
 * English chooses the article by the first sound, not by the first letter.
 * So, the article is wrong for a phrase that starts with a vowel sound spelled with
 * a consonant letter, such as "hour" or "MVP", or with a consonant sound spelled with
 * a vowel letter, such as "user" or "one". It may also be wrong for a phrase that starts
 * with a number, such as "42 events", because digits are skipped like any other character
 * before the first letter. Please write the article for such a phrase by hand.
 *
 * The function never throws, so it is safe to use when building an error message.
 *
 * @see withIndefiniteArticle
 */
public fun CharSequence.indefiniteArticle(): String {
    val letter = firstOrNull { it.isLetter() }?.lowercaseChar()
    return if (letter != null && letter in VOWELS) "an" else "a"
}

/**
 * Prefixes this noun phrase with its [indefinite article][indefiniteArticle].
 *
 * For example, "process manager" becomes "a process manager", and "event reactor"
 * becomes "an event reactor".
 */
public fun CharSequence.withIndefiniteArticle(): String = "${indefiniteArticle()} $this"

/**
 * The positions between two words of a camel-case text.
 *
 * The first word starts at the beginning of the text, whatever its first character.
 * Each next word starts with an upper-case letter that follows a lower-case letter or a digit,
 * or with the last upper-case letter of an acronym followed by a lower-case letter.
 */
private val camelCaseBoundary = Regex(
    "(?<=[\\p{Ll}\\p{Nd}])(?=\\p{Lu})" +
            "|(?<=\\p{Lu})(?=\\p{Lu}\\p{Ll})"
)

/**
 * Splits this camel-case text into its words, keeping their case.
 *
 * For example, `"ProcessManager"` gives `["Process", "Manager"]`, `"lowerCamelCase"`
 * gives `["lower", "Camel", "Case"]`, and `"HTTPServer"` gives `["HTTP", "Server"]`.
 * A word may end with digits, so `"Base64Encoder"` gives `["Base64", "Encoder"]`.
 * Characters other than letters and digits do not separate words, so `"snake_case"`
 * and `"Process Manager"` give one word each. An empty text gives no words.
 *
 * This function helps to name a kind of object after its class in a diagnostic message.
 * For example, the words of `"ProcessManager"`, lowercased and joined with spaces, give
 * "process manager", which [withIndefiniteArticle] turns into "a process manager".
 *
 * @see Iterable.camelCase
 */
public fun CharSequence.camelCaseWords(): List<String> =
    if (isEmpty()) {
        emptyList()
    } else {
        split(camelCaseBoundary)
    }
