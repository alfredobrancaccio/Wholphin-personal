package com.github.damontecres.wholphin.ui.redesign

import coil3.network.HttpException
import coil3.network.NetworkHeaders
import kotlinx.coroutines.delay
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import timber.log.Timber
import java.util.concurrent.TimeUnit

/*
 * Wholphin-Personal redesign: how the image behind a page is asked for. A server may take long to make
 * a large one smaller the first time: it is waited for longer than the others, and asked for again
 */

/** On the requests of backdrops only. It never leaves the app: [withPatientBackdrops] takes it away */
private const val PATIENT_HEADER = "X-Wholphin-Backdrop"
internal const val BACKDROP_READ_TIMEOUT_MS = 30_000

internal val PatientHeaders = NetworkHeaders.Builder().set(PATIENT_HEADER, "1").build()

/** The same client, which waits longer for the answer to the requests with [PatientHeaders] */
internal fun OkHttpClient.withPatientBackdrops(readTimeoutMs: Int = BACKDROP_READ_TIMEOUT_MS): OkHttpClient =
    newBuilder()
        .addInterceptor { chain ->
            val request = chain.request()
            if (request.header(PATIENT_HEADER) == null) {
                chain.proceed(request)
            } else {
                chain
                    .withReadTimeout(readTimeoutMs, TimeUnit.MILLISECONDS)
                    .proceed(request.newBuilder().removeHeader(PATIENT_HEADER).build())
            }
        }.build()

/**
 * As a JPEG: a large PNG would be sent as a PNG again, several times heavier & slower to make. A
 * backdrop has nothing transparent
 */
internal fun lightBackdropUrl(url: String?): String? =
    url
        ?.toHttpUrlOrNull()
        ?.newBuilder()
        ?.setQueryParameter("format", "Jpg")
        ?.setQueryParameter("quality", "90")
        ?.build()
        ?.toString()
        ?: url

/** An image which has not arrived */
internal class BackdropFailure(
    val cause: Throwable?,
) {
    private val code =
        generateSequence(cause) { it.cause }
            .filterIsInstance<HttpException>()
            .firstOrNull()
            ?.response
            ?.code

    /** What it is asked for again would answer the same: it is not there, or may not be seen */
    val isFinal = code != null && code in 400..499 && code != 408 && code != 429

    /** Only the kinds of the exceptions: their messages may have the address of the server */
    override fun toString(): String =
        code?.let { "HTTP $it" }
            ?: generateSequence(cause) { it.cause }.take(4).joinToString(" < ") { it.javaClass.simpleName }.ifEmpty { "no bitmap" }
}

/** Either the image or why it is not there */
internal class BackdropAnswer(
    val image: BackdropImage? = null,
    val failure: BackdropFailure? = null,
)

private val retryAfterMs = listOf(1_000L, 3_000L)

/**
 * Asks for the image, then again twice at most. Another title cancels it all, as it cancels the caller
 *
 * @param ask the number of the attempt, from 0
 */
internal suspend fun askBackdrop(
    itemId: String,
    width: Int,
    height: Int,
    now: () -> Long = System::nanoTime,
    ask: suspend (attempt: Int) -> BackdropAnswer,
): BackdropImage? {
    for (attempt in 0..retryAfterMs.size) {
        val start = now()
        val answer = ask(attempt)
        val failure = answer.failure ?: return answer.image
        Timber.w(
            "Backdrop failed: id=%s size=%dx%d attempt=%d/%d after=%dms %s",
            itemId,
            width,
            height,
            attempt + 1,
            retryAfterMs.size + 1,
            (now() - start) / 1_000_000,
            failure,
        )
        if (failure.isFinal || attempt == retryAfterMs.size) return null
        delay(retryAfterMs[attempt])
    }
    return null
}
