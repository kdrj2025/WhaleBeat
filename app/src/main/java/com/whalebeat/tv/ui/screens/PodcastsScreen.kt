package com.whalebeat.tv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.whalebeat.tv.data.MediaEntry
import com.whalebeat.tv.data.PodcastFeed
import com.whalebeat.tv.ui.AppViewModel
import com.whalebeat.tv.ui.components.CoverArt
import com.whalebeat.tv.ui.components.EmptyState
import com.whalebeat.tv.ui.components.PulsingDots
import com.whalebeat.tv.ui.components.SectionHeader
import com.whalebeat.tv.ui.components.TvButton
import com.whalebeat.tv.ui.components.formatDuration
import com.whalebeat.tv.ui.theme.Aqua
import com.whalebeat.tv.ui.theme.Dim
import com.whalebeat.tv.ui.theme.Foam
import com.whalebeat.tv.ui.theme.Glass
import com.whalebeat.tv.ui.theme.IceBlue
import com.whalebeat.tv.ui.theme.Line
import com.whalebeat.tv.ui.theme.Mist

/** 已订阅播客源列表 + 按 RSS 地址订阅。 */
@Composable
fun PodcastsScreen(vm: AppViewModel) {
    var feedUrl by remember { mutableStateOf("") }

    Column(Modifier.fillMaxSize().padding(horizontal = 44.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 12.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            SectionHeader(
                title = "播客",
                subtitle = "粘贴 RSS/Atom 订阅源地址，订阅你常听的节目",
                modifier = Modifier.weight(1f),
            )
            if (vm.podcastLoading) PulsingDots(Modifier.padding(bottom = 6.dp))
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                value = feedUrl,
                onValueChange = { feedUrl = it },
                singleLine = true,
                textStyle = androidx.compose.ui.text.TextStyle(color = Foam, fontSize = 14.sp),
                cursorBrush = SolidColor(Aqua),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x10FFFFFF))
                    .border(1.dp, Line, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                decorationBox = { inner ->
                    if (feedUrl.isEmpty()) Text("https://example.com/feed.xml", color = Dim, fontSize = 13.sp)
                    inner()
                },
            )
            Spacer(Modifier.width(12.dp))
            TvButton("订阅", { vm.subscribeFeed(feedUrl) }, icon = Icons.Filled.Add, compact = true)
        }

        vm.podcastError?.let {
            Spacer(Modifier.height(10.dp))
            Text(it, color = Mist, fontSize = 12.sp)
        }

        Spacer(Modifier.height(14.dp))

        if (vm.podcastFeeds.isEmpty()) {
            EmptyState(
                "还没有订阅播客",
                "在上方粘贴节目 RSS 地址并点订阅；单集可在订阅源里直接播放。",
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(vm.podcastFeeds, key = { _, f -> f.feedUrl }) { _, feed ->
                    PodcastFeedRow(
                        feed = feed,
                        onClick = { vm.openPodcast(feed) },
                        onUnsubscribe = { vm.unsubscribeFeed(feed.feedUrl) },
                    )
                }
            }
        }
    }
}

@Composable
private fun PodcastFeedRow(
    feed: PodcastFeed,
    onClick: () -> Unit,
    onUnsubscribe: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .fillMaxWidth()
            .height(70.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Glass)
            .border(1.dp, Line, RoundedCornerShape(14.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            CoverArt(
                url = feed.coverUrl,
                title = feed.title,
                modifier = Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                showWatermark = false,
            )
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(feed.title, color = Foam, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(feed.description.ifBlank { feed.feedUrl }, color = Dim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x14FFFFFF))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onUnsubscribe),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "取消订阅", tint = Mist, modifier = Modifier.size(17.dp))
            }
        }
    }
}

/** 单个订阅源的单集列表。 */
@Composable
fun PodcastDetailScreen(
    vm: AppViewModel,
    onPlay: (MediaEntry) -> Unit,
    onBack: () -> Unit,
) {
    val detail = vm.podcastDetail
    Column(Modifier.fillMaxSize().padding(horizontal = 44.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TvButton("返回", onBack, icon = Icons.Filled.ArrowBack, compact = true)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    detail?.title ?: "播客",
                    color = Foam,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                detail?.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, color = Dim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        when {
            vm.podcastDetailLoading -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                PulsingDots(Modifier)
            }
            vm.podcastDetailError != null -> Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                EmptyState("单集暂时加载不出来", vm.podcastDetailError.orEmpty())
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TvButton("重试", vm::retryPodcastDetail, icon = Icons.Filled.Refresh, compact = true)
                }
            }
            detail == null || detail.episodes.isEmpty() -> EmptyState("这个节目还没有可播放的单集", "可能是订阅源解析受限，换一个 RSS 地址试试。")
            else -> LazyColumn(
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                itemsIndexed(detail.episodes, key = { _, e -> e.id }) { _, episode ->
                    EpisodeRow(episode, onClick = { onPlay(episode) })
                }
            }
        }
    }
}

@Composable
private fun EpisodeRow(episode: MediaEntry, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Glass)
            .border(1.dp, Line, RoundedCornerShape(14.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            CoverArt(
                url = episode.coverSmall,
                title = episode.title,
                modifier = Modifier.size(46.dp).clip(RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                showWatermark = false,
            )
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(episode.title, color = Foam, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (episode.description.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(episode.description, color = Dim, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (episode.durationMs > 0) {
                Text(formatDuration(episode.durationMs), color = Mist, fontSize = 11.sp)
            }
        }
    }
}
