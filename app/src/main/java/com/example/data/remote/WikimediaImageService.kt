package com.example.data.remote

import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Open-source Wikimedia / Wikipedia REST image resolver (zero API key).
 * Resolves verified Commons thumbnail URLs when model-returned photo URLs are missing.
 */
class WikimediaImageService {
    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()
    }

    suspend fun findVehicleImageUrl(make: String, model: String, year: Int, interior: Boolean = false): String {
        if (make.isBlank() || model.isBlank()) return ""
        return withContext(Dispatchers.IO) {
            try {
                val queryText = if (interior) {
                    "$make $model interior dashboard"
                } else {
                    "$make $model $year"
                }
                val encoded = URLEncoder.encode(queryText, "UTF-8")
                val url = "https://en.wikipedia.org/w/api.php?action=query&generator=search&gsrsearch=$encoded&gsrlimit=3&prop=pageimages&piprop=thumbnail&pithumbsize=900&format=json"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "AutoDataProAndroid/1.0")
                    .build()
                client.newCall(request).execute().use { resp ->
                    if (!resp.isSuccessful) return@withContext ""
                    val body = resp.body?.string() ?: return@withContext ""
                    val pages = JSONObject(body)
                        .optJSONObject("query")
                        ?.optJSONObject("pages") ?: return@withContext ""
                    val keys = pages.keys()
                    while (keys.hasNext()) {
                        val pageObj = pages.optJSONObject(keys.next())
                        val thumb = pageObj?.optJSONObject("thumbnail")?.optString("source").orEmpty()
                        if (thumb.startsWith("https://")) {
                            return@withContext thumb
                        }
                    }
                    ""
                }
            } catch (_: Exception) {
                ""
            }
        }
    }
}
