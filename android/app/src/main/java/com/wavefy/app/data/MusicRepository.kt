package com.wavefy.app.data

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Legal, keyless music search.
 *  - Audius  -> full tracks (independent / Creative Commons)
 *  - Deezer  -> 30s official previews of the commercial catalog
 * No copyrighted audio is downloaded or re-hosted.
 */
class MusicRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    @Volatile
    private var audiusHost: String? = null

    private fun getJson(url: String): JsonObject? {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .build()
        return try {
            client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val body = resp.body?.string() ?: return null
                JsonParser.parseString(body).asJsonObject
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun JsonObject.str(key: String): String? =
        get(key)?.takeIf { !it.isJsonNull }?.asString

    private fun JsonObject.int(key: String): Int =
        get(key)?.takeIf { !it.isJsonNull }?.asInt ?: 0

    private fun JsonObject.obj(key: String): JsonObject? =
        get(key)?.takeIf { !it.isJsonNull }?.asJsonObject

    private fun resolveAudiusHost(): String? {
        audiusHost?.let { return it }
        val json = getJson("https://api.audius.co") ?: return null
        val arr = json.getAsJsonArray("data") ?: return null
        if (arr.size() == 0) return null
        val host = arr[0].asString
        audiusHost = host
        return host
    }

    private suspend fun searchAudius(query: String, limit: Int): List<Track> =
        withContext(Dispatchers.IO) {
            val host = resolveAudiusHost() ?: return@withContext emptyList()
            val q = URLEncoder.encode(query, "UTF-8")
            val json = getJson("$host/v1/tracks/search?query=$q&app_name=Wavefy&limit=$limit")
                ?: return@withContext emptyList()
            val arr = json.getAsJsonArray("data") ?: return@withContext emptyList()
            arr.mapNotNull { el ->
                val o = el.asJsonObject
                val id = o.str("id") ?: return@mapNotNull null
                val user = o.obj("user")
                val artwork = o.obj("artwork")?.str("480x480") ?: o.obj("artwork")?.str("150x150")
                Track(
                    id = "audius:$id",
                    source = "audius",
                    title = o.str("title") ?: "Unknown",
                    artist = user?.str("name") ?: user?.str("handle") ?: "Unknown",
                    album = "",
                    artwork = artwork,
                    durationSec = o.int("duration"),
                    isPreview = false,
                    streamUrl = "$host/v1/tracks/$id/stream?app_name=Wavefy"
                )
            }
        }

    private suspend fun searchDeezer(query: String, limit: Int): List<Track> =
        withContext(Dispatchers.IO) {
            val q = URLEncoder.encode(query, "UTF-8")
            val json = getJson("https://api.deezer.com/search?q=$q&limit=$limit")
                ?: return@withContext emptyList()
            val arr = json.getAsJsonArray("data") ?: return@withContext emptyList()
            arr.mapNotNull { el ->
                val o = el.asJsonObject
                val preview = o.str("preview") ?: return@mapNotNull null
                val id = o.str("id") ?: return@mapNotNull null
                val album = o.obj("album")
                Track(
                    id = "deezer:$id",
                    source = "deezer",
                    title = o.str("title") ?: "Unknown",
                    artist = o.obj("artist")?.str("name") ?: "Unknown",
                    album = album?.str("title") ?: "",
                    artwork = album?.str("cover_medium"),
                    durationSec = o.int("duration"),
                    isPreview = true,
                    streamUrl = preview
                )
            }
        }

    suspend fun search(query: String, limit: Int = 15): List<Track> = coroutineScope {
        val audius = async { searchAudius(query, limit) }
        val deezer = async { searchDeezer(query, limit) }
        val a = audius.await()
        val d = deezer.await()
        val merged = ArrayList<Track>(a.size + d.size)
        val n = maxOf(a.size, d.size)
        for (i in 0 until n) {
            if (i < a.size) merged.add(a[i])
            if (i < d.size) merged.add(d[i])
        }
        merged
    }
}
