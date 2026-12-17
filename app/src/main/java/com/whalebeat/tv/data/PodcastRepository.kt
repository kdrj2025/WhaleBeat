package com.whalebeat.tv.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.TimeUnit

/**
 * 播客 RSS / Atom 订阅源解析。
 *
 * 只依赖 Android 内置 XmlPullParser 与既有 OkHttp，不引入第三方 RSS 库，
 * 以保持纯 Kotlin/Java、兼容 32 位老电视盒子。
 */
class PodcastRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    /** 拉取并解析一个订阅源；失败抛异常由调用方兜底。 */
    suspend fun fetchFeed(feedUrl: String): PodcastFeed = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(feedUrl)
            .header("User-Agent", "WhaleBeat/1.5 (Android TV podcast client)")
            .get()
            .build()
        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("订阅源返回 ${resp.code}")
            val body = resp.body?.bytes() ?: throw IllegalStateException("订阅源为空")
            parse(feedUrl, body)
        }
    }

    private fun parse(feedUrl: String, body: ByteArray): PodcastFeed {
        val parser = XmlPullParserFactory.newInstance().apply {
            isNamespaceAware = false
        }.newPullParser()
        parser.setInput(body.inputStream(), "UTF-8")

        var feedTitle = ""
        var feedCover: String? = null
        var feedDesc = ""
        val episodes = mutableListOf<MediaEntry>()

        var event = parser.eventType
        var tag = ""
        var currentItem: MutableMap<String, String>? = null
        var inItem = false

        fun flushItem() {
            val m = currentItem ?: return
            val stream = m["enclosure"] ?: m["audio"] ?: m["media"] ?: return
            val title = m["title"]?.ifBlank { null } ?: "未命名单集"
            episodes.add(
                MediaEntry(
                    id = m["guid"] ?: UUID.nameUUIDFromBytes(stream.toByteArray()).toString(),
                    title = title,
                    subtitle = feedTitle,
                    coverUrl = m["image"] ?: feedCover,
                    streamUrl = stream,
                    durationMs = parseDuration(m["duration"]),
                    kind = SourceKind.PODCAST,
                    description = m["description"].orEmpty(),
                    linkUrl = m["link"].orEmpty(),
                ),
            )
        }

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    tag = parser.name?.lowercase(Locale.ROOT).orEmpty()
                    when (tag) {
                        "item", "entry" -> {
                            inItem = true
                            currentItem = mutableMapOf()
                        }
                        "enclosure", "link" -> {
                            val href = parser.getAttributeValue(null, "href")
                            val url = parser.getAttributeValue(null, "url")
                            val rel = parser.getAttributeValue(null, "rel")
                            val type = parser.getAttributeValue(null, "type").orEmpty()
                            val candidate = href ?: url
                            if (inItem && currentItem != null && candidate != null) {
                                val isAudio = type.startsWith("audio") ||
                                    candidate.endsWith(".mp3", true) ||
                                    candidate.endsWith(".m4a", true)
                                if (rel == "enclosure" || isAudio || currentItem["enclosure"] == null) {
                                    currentItem["enclosure"] = candidate
                                }
                            } else if (!inItem && feedCover == null && tag == "link" && href != null &&
                                (type.startsWith("image") || rel == "image")
                            ) {
                                feedCover = href
                            }
                        }
                        "image", "icon", "logo" -> {
                            val href = parser.getAttributeValue(null, "href")
                            if (inItem && currentItem != null) {
                                currentItem["image"] = href ?: currentItem["image"].orEmpty()
                            } else {
                                feedCover = href ?: feedCover
                            }
                        }
                        else -> Unit
                    }
                }
                XmlPullParser.TEXT -> {
                    val text = parser.text?.trim().orEmpty()
                    if (text.isEmpty()) {
                        event = parser.next(); continue
                    }
                    when {
                        inItem && currentItem != null -> when (tag) {
                            "title" -> currentItem["title"] = text
                            "link" -> currentItem["link"] = text
                            "description", "summary", "content" ->
                                currentItem["description"] = stripHtml(text)
                            "guid" -> currentItem["guid"] = text
                            "duration" -> currentItem["duration"] = text
                            "pubdate", "published", "updated" ->
                                currentItem["pubDate"] = parseDate(text).toString()
                            "image" -> currentItem["image"] = text
                            "enclosure" -> Unit
                        }
                        !inItem -> when (tag) {
                            "title" -> feedTitle = text
                            "description", "subtitle", "summary" -> feedDesc = stripHtml(text)
                            "image", "icon", "logo" -> if (feedCover == null) feedCover = text
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name?.lowercase(Locale.ROOT) in listOf("item", "entry")) {
                        flushItem()
                        inItem = false
                        currentItem = null
                    }
                }
            }
            event = parser.next()
        }
        flushItem()

        return PodcastFeed(
            feedUrl = feedUrl,
            title = feedTitle.ifBlank { feedUrl },
            coverUrl = feedCover,
            description = feedDesc,
            episodes = episodes,
        )
    }

    private fun parseDuration(raw: String?): Long {
        if (raw.isNullOrBlank()) return 0L
        val trimmed = raw.trim()
        trimmed.toLongOrNull()?.let { return it * 1000L }
        val parts = trimmed.split(":")
        return runCatching {
            when (parts.size) {
                3 -> {
                    val h = parts[0].toLong(); val m = parts[1].toLong(); val s = parts[2].toLong()
                    (h * 3600 + m * 60 + s) * 1000L
                }
                2 -> ((parts[0].toLong() * 60) + parts[1].toLong()) * 1000L
                else -> 0L
            }
        }.getOrDefault(0L)
    }

    private fun parseDate(raw: String): Long {
        val formats = listOf(
            "EEE, dd MMM yyyy HH:mm:ss z",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd HH:mm:ss",
        )
        for (f in formats) {
            runCatching {
                return SimpleDateFormat(f, Locale.US).parse(raw)?.time ?: 0L
            }
        }
        return 0L
    }

    private fun stripHtml(html: String): String =
        html.replace(Regex("<[^>]*>"), "")
            .replace("&nbsp;", " ")
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"" )
            .trim()

    @Suppress("unused")
    private fun Date?.epoch(): Long = this?.time ?: 0L
}
