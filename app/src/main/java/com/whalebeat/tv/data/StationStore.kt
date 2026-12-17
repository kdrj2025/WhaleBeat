package com.whalebeat.tv.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * 本地保存用户手动添加的网络电台（直链流地址）。
 *
 * 仅存名称、流地址、封面等元信息，不缓存音频；沿用 [LibraryStore] 同款
 * SharedPreferences + JSON 方案，不引入数据库。
 */
class StationStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("whale_stations", Context.MODE_PRIVATE)

    private val _stations = MutableStateFlow(read())
    val stations: StateFlow<List<MediaEntry>> = _stations.asStateFlow()

    fun upsert(station: MediaEntry) {
        val current = _stations.value.filterNot { it.id == station.id }
        _stations.value = (listOf(station) + current).take(100)
        write(_stations.value)
    }

    fun remove(id: String) {
        _stations.value = _stations.value.filterNot { it.id == id }
        write(_stations.value)
    }

    private fun read(): List<MediaEntry> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                MediaEntry(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    subtitle = o.optString("subtitle"),
                    coverUrl = o.optString("coverUrl").takeIf { it.isNotBlank() },
                    streamUrl = o.optString("streamUrl"),
                    durationMs = o.optLong("durationMs"),
                    kind = SourceKind.RADIO,
                    description = o.optString("description"),
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun write(list: List<MediaEntry>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("title", s.title)
                    put("subtitle", s.subtitle)
                    put("coverUrl", s.coverUrl.orEmpty())
                    put("streamUrl", s.streamUrl)
                    put("durationMs", s.durationMs)
                    put("description", s.description)
                },
            )
        }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    companion object {
        private const val KEY = "stations"
    }
}
