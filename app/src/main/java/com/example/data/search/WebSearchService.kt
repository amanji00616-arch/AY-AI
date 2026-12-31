package com.example.data.search

import com.example.core.WebSearchProvider
import com.example.data.local.WebSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URI
import java.util.concurrent.TimeUnit

class WebSearchService(
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
) {
    companion object {
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    }

    suspend fun search(
        query: String,
        provider: WebSearchProvider,
        apiKey: String,
        cx: String = "",
        maxResults: Int = 5
    ): List<WebSource> = withContext(Dispatchers.IO) {
        if (provider == WebSearchProvider.NONE || apiKey.isBlank()) {
            throw IllegalStateException(
                "Web search is not configured yet. Add a Tavily, Brave, or Google CSE API key in Settings -> Web Search to fetch live results."
            )
        }
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return@withContext emptyList()

        when (provider) {
            WebSearchProvider.TAVILY -> searchTavily(cleanQuery, apiKey, maxResults)
            WebSearchProvider.BRAVE -> searchBrave(cleanQuery, apiKey, maxResults)
            WebSearchProvider.GOOGLE_CSE -> {
                if (cx.isBlank()) {
                    throw IllegalStateException("Google Programmable Search requires a Search Engine ID (CX).")
                }
                searchGoogleCse(cleanQuery, apiKey, cx, maxResults)
            }
            WebSearchProvider.NONE -> emptyList()
        }
    }

    private fun searchTavily(query: String, apiKey: String, maxResults: Int): List<WebSource> {
        val payload = JSONObject().apply {
            put("api_key", apiKey)
            put("query", query)
            put("search_depth", "basic")
            put("max_results", maxResults)
        }
        val request = Request.Builder()
            .url("https://api.tavily.com/search")
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Tavily search failed (HTTP ${response.code}). Verify your API key.")
            }
            val results = JSONObject(raw).optJSONArray("results") ?: return emptyList()
            return (0 until results.length()).mapNotNull { i ->
                val item = results.optJSONObject(i) ?: return@mapNotNull null
                val url = item.optString("url")
                if (url.isBlank()) return@mapNotNull null
                WebSource(
                    title = item.optString("title", url),
                    url = url,
                    snippet = item.optString("content", "").take(260),
                    domain = extractDomain(url)
                )
            }
        }
    }

    private fun searchBrave(query: String, apiKey: String, maxResults: Int): List<WebSource> {
        val url = "https://api.search.brave.com/res/v1/web/search".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("q", query)
            ?.addQueryParameter("count", maxResults.toString())
            ?.build() ?: throw IllegalStateException("Invalid Brave Search URL.")

        val request = Request.Builder()
            .url(url)
            .addHeader("Accept", "application/json")
            .addHeader("X-Subscription-Token", apiKey)
            .get()
            .build()

        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Brave search failed (HTTP ${response.code}). Verify your API key.")
            }
            val results = JSONObject(raw)
                .optJSONObject("web")
                ?.optJSONArray("results") ?: return emptyList()
            return (0 until results.length()).mapNotNull { i ->
                val item = results.optJSONObject(i) ?: return@mapNotNull null
                val link = item.optString("url")
                if (link.isBlank()) return@mapNotNull null
                WebSource(
                    title = item.optString("title", link),
                    url = link,
                    snippet = item.optString("description", "").take(260),
                    domain = extractDomain(link)
                )
            }
        }
    }

    private fun searchGoogleCse(
        query: String,
        apiKey: String,
        cx: String,
        maxResults: Int
    ): List<WebSource> {
        val url = "https://www.googleapis.com/customsearch/v1".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("key", apiKey)
            ?.addQueryParameter("cx", cx)
            ?.addQueryParameter("q", query)
            ?.addQueryParameter("num", maxResults.coerceIn(1, 10).toString())
            ?.build() ?: throw IllegalStateException("Invalid Google CSE URL.")

        val request = Request.Builder().url(url).get().build()
        client.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Google Search failed (HTTP ${response.code}). Check API key and CX.")
            }
            val items = JSONObject(raw).optJSONArray("items") ?: return emptyList()
            return (0 until items.length()).mapNotNull { i ->
                val item = items.optJSONObject(i) ?: return@mapNotNull null
                val link = item.optString("link")
                if (link.isBlank()) return@mapNotNull null
                WebSource(
                    title = item.optString("title", link),
                    url = link,
                    snippet = item.optString("snippet", "").take(260),
                    domain = extractDomain(link)
                )
            }
        }
    }

    fun buildContextBlock(sources: List<WebSource>): String {
        if (sources.isEmpty()) return ""
        return buildString {
            append("CURRENT WEB SEARCH RESULTS (use these to answer with up-to-date facts; clearly distinguish web facts from general knowledge and cite source names):\n")
            sources.forEachIndexed { idx, s ->
                append("[${idx + 1}] ${s.title} (${s.domain})\n")
                append("URL: ${s.url}\n")
                if (s.snippet.isNotBlank()) {
                    append("Excerpt: ${s.snippet}\n")
                }
                append("\n")
            }
        }
    }

    private fun extractDomain(url: String): String = try {
        URI(url).host?.removePrefix("www.").orEmpty().ifBlank { url }
    } catch (_: Exception) {
        url
    }
}
