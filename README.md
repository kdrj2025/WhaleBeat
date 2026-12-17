# WhaleBeat（二改 fork）

基于上游 [2539421072/WhaleBeat](https://github.com/2539421072/WhaleBeat) v1.5.1 二次修改，保留原有酷狗概念版播放能力，新增：

- **网络电台**：手动添加广播流直链（mp3 / aac / HLS），本地保存、一键播放；连续流不参与音乐队列与切歌。
- **播客订阅**：粘贴 RSS / Atom 订阅源地址即可订阅，解析节目与单集，单集直链播放。

## 协议

新增代码与上游一样以 **GPL-3.0** 开源；衍生版本继续遵守 GPL-3.0，保留原作者版权与许可证声明。版本号暂沿用上游 `1.5.1`，待测试认可后再递增。

## 本次二改涉及的代码

新增：

- `app/src/main/java/com/whalebeat/tv/data/ExtModels.kt`：通用可播放条目与来源类型模型
- `app/src/main/java/com/whalebeat/tv/data/StationStore.kt`：网络电台本地存储
- `app/src/main/java/com/whalebeat/tv/data/PodcastStore.kt`：播客订阅本地存储
- `app/src/main/java/com/whalebeat/tv/data/PodcastRepository.kt`：RSS / Atom 解析
- `app/src/main/java/com/whalebeat/tv/ui/screens/RadioScreen.kt`：网络电台页
- `app/src/main/java/com/whalebeat/tv/ui/screens/PodcastsScreen.kt`：播客订阅与单集详情页

改动既有文件：`player/PlayerManager.kt`、`ui/App.kt`、`ui/AppViewModel.kt`、`ui/PlayerScreen.kt`。

## 说明

当前环境的 GitHub 连接器仅支持文本文件写入，无法直接上传 git 提交历史与二进制素材（应用图标、桌宠帧动画、截图）。完整可编译工程（含上游 v1.5.1 基线、全部素材与本地提交历史）在随附源码包中；在本机配置好 git 凭证后，可进入目录执行：

```bash
git remote set-url origin https://github.com/kdrj2025/WhaleBeat.git
git push -u origin main
```

如需用本地完整历史覆盖本环境写入的快照，可在确认无他人协作后执行 `git push -u origin main --force`。
