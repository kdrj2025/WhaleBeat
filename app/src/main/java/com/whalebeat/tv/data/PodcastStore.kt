package com.whalebeat.tv.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * 保存已订阅的播客源 URL 及缓存的节目元信息。单集列表不持久化，
 * 进入订阅源时实时拉取 RSS/Atom。
 */
class PodcastStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("whale_podcasts", Context.MODE_PRIVATE)

    private val _feeds = MutableStateFlow(read())
    val feeds: StateFlow<List<PodcastFeed>> = _feeds.asStateFlow()

    fun isSubscribed(feedUrl: String): Boolean =
        _feeds.value.any { it.feedUrl == feedUrl }

    fun subscribe(feed: PodcastFeed) {
        val current = _feeds.value.filterNot { it.feedUrl == feed.feedUrl }
        _feeds.value = (listOf(feed) + current).take(100)
        write(_feeds.value)
    }

    fun unsubscribe(feedUrl: String) {
        _feeds.value = _feeds.value.filterNot { it.feedUrl == feedUrl }
        write(_feeds.value)
    }

    /** 用最新拉到的元信息刷新缓存（不覆盖订阅关系）。 */
    fun refreshMeta(feed: PodcastFeed) {
        _feeds.value = _feeds.value.map {
            if (it.feedUrl == feed.feedUrl) {
                it.copy(title = feed.title, coverUrl = feed.coverUrl, description = feed.description)
            } else it
        }
        write(_feeds.value)
    }

    private fun read(): List<PodcastFeed> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                PodcastFeed(
                    feedUrl = o.optString("feedUrl"),
                    title = o.optString("title"),
                    coverUrl = o.optString("coverUrl").takeIf { it.isNotBlank() },
                    description = o.optString("description"),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun write(list: List<PodcastFeed>) {
        val arr = JSONArray()
        list.forEach { f ->
            arr.put(
                JSONObject().apply {
                    put("feedUrl", f.feedUrl)
                    put("title", f.title)
                    put("coverUrl", f.coverUrl.orEmpty())
                    put("description", f.description)
                },
            )
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    companion object {
        private const val KEY = "feeds"
    }
}
