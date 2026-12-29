package com.music.bitchord.data.innertube

import com.music.bitchord.data.Http
import com.music.bitchord.data.TrackLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * Last resort of this fork, asked only after InnerTubeX and NewPipe have both
 * failed in [StreamResolver]: public Piped instances, then Invidious ones.
 *
 * These are third-party servers. Each one asked sees the videoId and the
 * device's IP address, and they come and go, so edit the two lists as needed.
 */
internal object FallbackStreamResolver {
    private val PIPED_INSTANCES = listOf(
        "https://api.piped.private.coffee",
        "https://pipedapi.ducks.party",
        "https://pipedapi.kavin.rocks",
    )

    private val INVIDIOUS_INSTANCES = listOf(
        "https://yt.chocolatemoo53.com",
    )

    private const val TAG = "FallbackResolver"

    /** Per request, and for the whole fallback: a dead list must not leave a track spinning. */
    private const val CALL_TIMEOUT_SECONDS = 3L
    private const val TOTAL_TIMEOUT_MS = 8_000L

    /** How many of one instance's formats are probed before moving on. */
    private const val PROBES_PER_INSTANCE = 2

    private val PLAYABLE_TYPES = setOf("audio/mp4", "audio/webm")

    private val client by lazy {
        Http.client.newBuilder().callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS).build()
    }

    private class Candidate(val url: String, val kbps: Int, val mimeType: String)

    private class Source(
        val name: String,
        val instance: String,
        val path: (videoId: String) -> String,
        val parse: (body: JsonObject, instance: String) -> List<Candidate>,
    )

    private val sources = PIPED_INSTANCES.map { Source("Piped", it, { id -> "/streams/$id" }, ::parsePiped) } +
        INVIDIOUS_INSTANCES.map { Source("Invidious", it, { id -> "/api/v1/videos/$id?local=true" }, ::parseInvidious) }

    /**
     * @param isPlayable proves a URL serves audio before it is handed to the player.
     * @return null when no instance had a playable stream; the caller keeps its original error.
     */
    suspend fun resolve(
        videoId: String,
        maxKbps: Int,
        isPlayable: (String) -> Boolean,
    ): StreamResolver.Stream? = withTimeoutOrNull(TOTAL_TIMEOUT_MS) {
        for (source in sources) {
            val label = "${source.name} ${source.instance}"
            try {
                val stream = runInterruptible(Dispatchers.IO) {
                    val candidates = source.parse(fetch(source.instance + source.path(videoId)), source.instance)
                    preferred(candidates, maxKbps)
                        .take(PROBES_PER_INSTANCE)
                        .firstOrNull { isPlayable(it.url) }
                        ?.let { StreamResolver.Stream(url = it.url, kbps = it.kbps, mimeType = it.mimeType) }
                }
                if (stream != null) {
                    TrackLog.d(TAG, "[FallbackResolver] $label succeeded for $videoId @ ${stream.kbps}kbps")
                    return@withTimeoutOrNull stream
                }
                TrackLog.w(TAG, "[FallbackResolver] $label had no playable audio for $videoId")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                TrackLog.w(TAG, "[FallbackResolver] $label failed for $videoId: ${e.javaClass.simpleName}: ${e.message}")
            }
        }
        null
    }.also { if (it == null) TrackLog.w(TAG, "[FallbackResolver] every tier failed for $videoId") }

    /** At or under the ceiling from best to worst, then what is over it from cheapest up. */
    private fun preferred(candidates: List<Candidate>, maxKbps: Int): List<Candidate> {
        val (within, over) = candidates.partition { it.kbps <= maxKbps }
        return within.sortedByDescending { it.kbps } + over.sortedBy { it.kbps }
    }

    private fun fetch(url: String): JsonObject =
        client.newCall(Request.Builder().url(url).build()).execute().use { response ->
            check(response.isSuccessful) { "HTTP ${response.code}" }
            Json.parseToJsonElement(checkNotNull(response.body?.string()) { "empty body" }).jsonObject
        }

    private fun parsePiped(body: JsonObject, instance: String): List<Candidate> =
        audioCandidates(body["audioStreams"], instance, typeKey = "mimeType")

    private fun parseInvidious(body: JsonObject, instance: String): List<Candidate> =
        audioCandidates(body["adaptiveFormats"], instance, typeKey = "type")

    private fun audioCandidates(list: JsonElement?, instance: String, typeKey: String): List<Candidate> =
        list?.jsonArray.orEmpty().mapNotNull { element ->
            val format = element.jsonObject
            // Invidious appends the codec: `audio/webm; codecs="opus"`.
            val mimeType = format.text(typeKey)?.substringBefore(';')?.trim()
            if (mimeType == null || mimeType !in PLAYABLE_TYPES) return@mapNotNull null
            // Invidious may answer with a path on its own host.
            val url = format.text("url")?.let { instance.toHttpUrl().resolve(it) } ?: return@mapNotNull null
            // Bits per second; a number from Piped, a string from Invidious.
            val kbps = (format.text("bitrate")?.toIntOrNull() ?: 0) / 1000
            Candidate(url.toString(), kbps, mimeType)
        }

    private fun JsonObject.text(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull
}
