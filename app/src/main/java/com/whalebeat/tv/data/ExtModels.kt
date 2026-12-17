package com.whalebeat.tv.data

/**
 * 播放来源类型。
 *
 * [MUSIC] 走既有酷狗链路：先 resolvePlayback 取直链，再拉歌词、进队列。
 * [PODCAST] / [RADIO] 为直链来源：拿到可播放 URL 后直接交给 ExoPlayer，
 * 不走酷狗接口、不拉歌词，也不进入音乐队列。
 */
enum class SourceKind { MUSIC, PODCAST, RADIO }

/**
 * 通用可播放条目，与酷狗 [Song] 解耦。
 *
 * 用于播客单集、网络电台以及任何可直接播放的音频直链。
 * [streamUrl] 是播放器直接消费的音频地址；[durationMs] 未知（连续流）时填 0。
 */
data class MediaEntry(
    val id: String,
    val title: String,
    /** 副标题：主播 / 电台名 / 节目名。 */
    val subtitle: String,
    val coverUrl: String?,
    val streamUrl: String,
    val durationMs: Long = 0L,
    val kind: SourceKind,
    val description: String = "",
    /** 播客单集原文链接（可选，用于跳转）。 */
    val linkUrl: String = "",
) {
    val coverLarge: String? get() = coverUrl
    val coverSmall: String? get() = coverUrl
}

/** 一个播客订阅源（RSS/Atom feed）及其最近拉到的单集。 */
data class PodcastFeed(
    val feedUrl: String,
    val title: String,
    val coverUrl: String?,
    val description: String = "",
    val episodes: List<MediaEntry> = emptyList(),
)
