package com.github.damontecres.wholphin.ui.redesign.photos

/*
 * Wholphin-Personal: which title of the slideshow's list is shown, & in which order
 */

import java.util.UUID
import kotlin.random.Random

/**
 * Where [id] is in the slideshow's list. The list is the grid's one without albums (& videos, unless
 * the slideshow plays them), so the title is at its place in the grid or before it
 *
 * @param from its place in the grid, negative when unknown: then the whole list is searched
 * @return null if it is not there, such as with a random order
 */
internal suspend fun locatePhoto(
    size: Int,
    from: Int,
    id: UUID,
    idAt: suspend (Int) -> UUID?,
): Int? {
    val start = if (from < 0) -1 else from.coerceAtMost(size - 1)
    for (index in start downTo 0) if (idAt(index) == id) return index
    for (index in start + 1 until size) if (idAt(index) == id) return index
    return null
}

/** Every place of the list once, mixed. Only numbers are kept, however large the album is */
internal fun shuffledOrder(
    size: Int,
    random: Random = Random.Default,
): IntArray {
    val order = IntArray(size) { it }
    for (index in size - 1 downTo 1) {
        val other = random.nextInt(index + 1)
        order[index] = order[other].also { order[other] = order[index] }
    }
    return order
}
