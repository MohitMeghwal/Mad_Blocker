package com.madblocker.sponsorblock

import com.madblocker.data.model.SponsorBlockCategory
import com.madblocker.data.model.SponsorBlockSegment
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class SponsorBlockApi {
    /**
     * Queries the free public SponsorBlock community API.
     * Note: Requires a compatible playback environment to skip segments.
     */
    suspend fun fetchSkipSegments(
        videoId: String,
        categories: Set<SponsorBlockCategory>
    ): Result<List<SponsorBlockSegment>> = withContext(Dispatchers.IO) {
        val cleanId = videoId.trim()
        if (cleanId.length !in 6..20 || categories.isEmpty()) {
            return@withContext Result.success(emptyList())
        }
        runCatching {
            val catJson = JSONArray().apply {
                categories.forEach { put(it.apiKey) }
            }.toString()
            val encodedCats = URLEncoder.encode(catJson, "UTF-8")
            val encodedId = URLEncoder.encode(cleanId, "UTF-8")
            val url = URL("https://sponsor.ajay.app/api/skipSegments?videoID=$encodedId&categories=$encodedCats")

            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("Accept", "application/json")
            }
            try {
                when (conn.responseCode) {
                    200 -> {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        val array = JSONArray(body)
                        val segments = ArrayList<SponsorBlockSegment>(array.length())
                        for (i in 0 until array.length()) {
                            val obj = array.getJSONObject(i)
                            val seg = obj.getJSONArray("segment")
                            segments.add(
                                SponsorBlockSegment(
                                    category = obj.optString("category", "sponsor"),
                                    startSeconds = seg.optDouble(0, 0.0),
                                    endSeconds = seg.optDouble(1, 0.0),
                                    uuid = obj.optString("UUID", "")
                                )
                            )
                        }
                        segments
                    }
                    404 -> emptyList()
                    else -> throw IllegalStateException("HTTP ${conn.responseCode}")
                }
            } finally {
                conn.disconnect()
            }
        }
    }
}
