package com.whalebeat.tv.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Radio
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.whalebeat.tv.data.MediaEntry
import com.whalebeat.tv.ui.AppViewModel
import com.whalebeat.tv.ui.components.CoverArt
import com.whalebeat.tv.ui.components.EmptyState
import com.whalebeat.tv.ui.components.SectionHeader
import com.whalebeat.tv.ui.components.TvButton
import com.whalebeat.tv.ui.theme.Aqua
import com.whalebeat.tv.ui.theme.Dim
import com.whalebeat.tv.ui.theme.Foam
import com.whalebeat.tv.ui.theme.Glass
import com.whalebeat.tv.ui.theme.IceBlue
import com.whalebeat.tv.ui.theme.Line
import com.whalebeat.tv.ui.theme.Mist

/**
 * 网络电台页：本地保存的直链广播流。点击即播，连续流不参与音乐队列与切歌。
 */
@Composable
fun RadioScreen(
    vm: AppViewModel,
    onPlay: (MediaEntry) -> Unit,
) {
    var showForm by remember { mutableStateOf(false) }
    val firstRowFocus = remember { FocusRequester() }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(horizontal = 44.dp)) {
            Row(
                Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 12.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                SectionHeader(
                    title = "网络电台",
                    subtitle = "添加广播流地址，在电视上直接收听",
                    modifier = Modifier.weight(1f),
                )
                TvButton("添加电台", { showForm = true }, icon = Icons.Filled.Add, compact = true)
            }

            if (vm.stations.isEmpty()) {
                EmptyState(
                    "还没有收藏电台",
                    "点右上角「添加电台」，填入广播流地址（mp3/aac/hls 直链）即可收听。",
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(vertical = 4.dp, horizontal = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    itemsIndexed(vm.stations, key = { _, s -> s.id }) { index, station ->
                        StationRow(
                            station = station,
                            focus = if (index == 0) firstRowFocus else null,
                            onClick = { onPlay(station) },
                            onDelete = { vm.removeStation(station.id) },
                        )
                    }
                }
            }
        }

        if (showForm) {
            StationForm(
                onCancel = { showForm = false },
                onSave = { name, url, subtitle, cover ->
                    if (vm.addStation(name, url, subtitle, cover)) showForm = false
                },
            )
        }
    }
}

@Composable
private fun StationRow(
    station: MediaEntry,
    focus: FocusRequester?,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    Box(
        Modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (focused) Color(0x16FFFFFF) else Glass)
            .border(1.dp, if (focused) IceBlue.copy(alpha = 0.7f) else Line, RoundedCornerShape(14.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .then(if (focus != null) Modifier.focusRequester(focus) else Modifier),
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            CoverArt(
                url = station.coverSmall,
                title = station.title,
                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)),
                shape = RoundedCornerShape(10.dp),
                showWatermark = false,
            )
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    station.title,
                    color = Foam,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    station.subtitle.ifBlank { station.streamUrl },
                    color = Dim,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x14FFFFFF))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Delete, contentDescription = "删除电台", tint = Mist, modifier = Modifier.size(17.dp))
            }
        }
    }
}

@Composable
private fun StationForm(
    onCancel: () -> Unit,
    onSave: (name: String, url: String, subtitle: String, cover: String?) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var subtitle by remember { mutableStateOf("") }
    var cover by remember { mutableStateOf("") }
    var nameField = remember { FocusRequester() }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x80000000))
            .padding(horizontal = 44.dp, vertical = 60.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .width(560.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xFF141B29))
                .border(1.dp, Line, RoundedCornerShape(22.dp))
                .padding(26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Radio, contentDescription = null, tint = Aqua, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("添加网络电台", color = Foam, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            }

            FormField(label = "电台名称", value = name, placeholder = "例如：音乐之声", focus = nameField) { name = it }
            FormField(label = "广播流地址", value = url, placeholder = "https://…/stream.mp3", singleLine = true) { url = it }
            FormField(label = "副标题（可选）", value = subtitle, placeholder = "频道 / 简介") { subtitle = it }
            FormField(label = "封面地址（可选）", value = cover, placeholder = "https://…/cover.jpg", singleLine = true) { cover = it }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TvButton("取消", onCancel, compact = true)
                TvButton(
                    "保存",
                    onClick = { onSave(name, url, subtitle, cover.ifBlank { null }) },
                    primary = true,
                    compact = true,
                )
            }
        }
    }
}

@Composable
private fun FormField(
    label: String,
    value: String,
    placeholder: String,
    focus: FocusRequester? = null,
    singleLine: Boolean = false,
    onChange: (String) -> Unit,
) {
    Column {
        Text(label, color = Mist, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        BasicTextField(
            value = value,
            onValueChange = onChange,
            singleLine = singleLine,
            textStyle = androidx.compose.ui.text.TextStyle(color = Foam, fontSize = 14.sp),
            cursorBrush = SolidColor(Aqua),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0x10FFFFFF))
                .border(1.dp, Line, RoundedCornerShape(12.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .then(if (focus != null) Modifier.focusRequester(focus) else Modifier),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(placeholder, color = Dim, fontSize = 13.sp)
                }
                inner()
            },
        )
    }
}
