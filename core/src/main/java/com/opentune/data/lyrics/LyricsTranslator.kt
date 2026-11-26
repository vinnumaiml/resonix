package com.opentune.data.lyrics

import com.opentune.data.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

/**
 * High-performance, on-demand bilingual translator for song lyrics.
 * Translates foreign language lyrics lines into English (or user target language)
 * in single batched network requests, with local memory caching.
 */
object LyricsTranslator {

    private val cache = ConcurrentHashMap<String, List<String?>>()

    /**
     * Translates a list of [lines] for a song [cacheKey].
     * Returns a list of translated lines aligned with the original indices.
     */
    suspend fun translateLines(cacheKey: String, lines: List<String>, targetLang: String = "en"): List<String?> = withContext(Dispatchers.IO) {
        if (lines.isEmpty()) return@withContext emptyList()
        val key = "$cacheKey-$targetLang"
        cache[key]?.let { return@withContext it }

        // Filter out blank lines and join with distinctive separator to translate in 1 batch
        val nonBlank = lines.mapIndexedNotNull { index, text ->
            if (text.isNotBlank()) index to text.trim() else null
        }
        if (nonBlank.isEmpty()) return@withContext List(lines.size) { null }

        try {
            // Join non-blank lines with a delimiter that translates cleanly without being altered
            val combinedText = nonBlank.joinToString("\n") { it.second }
            val encoded = URLEncoder.encode(combinedText, "UTF-8")
            val url = "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$targetLang&dt=t&q=$encoded"

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                .build()

            val response = Http.client.newCall(request).execute()
            if (!response.isSuccessful) return@withContext List(lines.size) { null }

            val body = response.body?.string() ?: return@withContext List(lines.size) { null }
            val json = JSONArray(body)
            val partsArray = json.optJSONArray(0) ?: return@withContext List(lines.size) { null }

            val translatedFull = StringBuilder()
            for (i in 0 until partsArray.length()) {
                val part = partsArray.optJSONArray(i)
                val transSegment = part?.optString(0).orEmpty()
                translatedFull.append(transSegment)
            }

            val translatedSplit = translatedFull.toString().lines()
            val result = MutableList<String?>(lines.size) { null }

            for (i in nonBlank.indices) {
                val originalIdx = nonBlank[i].first
                val translatedLine = translatedSplit.getOrNull(i)?.trim()
                if (!translatedLine.isNullOrBlank() && !translatedLine.equals(nonBlank[i].second, ignoreCase = true)) {
                    result[originalIdx] = translatedLine
                }
            }

            cache[key] = result
            result
        } catch (e: Exception) {
            List(lines.size) { null }
        }
    }

    fun clearCache() {
        cache.clear()
    }
}
