<p align="center"><a href="README.md">English</a> · <strong>简体中文</strong></p>

<div align="center">
  <img src="docs/images/app-icon.png" alt="HyperCanvas 应用图标" width="128" height="128" />
  <h1>HyperCanvas</h1>
  <p><strong>把 Spotify Canvas 带到 HyperOS 4 锁屏</strong></p>
  <p>
    <a href="https://github.com/Lewewe/HyperCanvas/releases"><img alt="下载" src="https://img.shields.io/github/v/release/Lewewe/HyperCanvas?include_prereleases&amp;style=flat-square&amp;label=Download&amp;color=f38caf" /></a>
    <a href="https://t.me/HyperMusicCoverEnhanced"><img alt="官方 Telegram 群组" src="https://img.shields.io/badge/Telegram-Official_group-26A5E4?style=flat-square&amp;logo=telegram" /></a>
    <a href="https://t.me/HyperMusicCoverEnhancedChannel"><img alt="官方 Telegram 频道" src="https://img.shields.io/badge/Telegram-Official_channel-26A5E4?style=flat-square&amp;logo=telegram" /></a>
    <a href="LICENSE"><img alt="AGPL-3.0 许可证" src="https://img.shields.io/badge/License-AGPL--3.0-ffaaa3?style=flat-square" /></a>
    <a href="https://github.com/Lewewe/HyperCanvas">
    <img src="https://img.shields.io/github/stars/Lewewe/HyperCanvas?style=for-the-badge&logo=github&label=Star&color=yellow" alt="在 GitHub 上 Star">
    </a>
  </p>
</div>

> [!IMPORTANT]
> HyperCanvas 只能作为 **[HyperMusicCover-Enhanced](https://github.com/Lewewe/HyperMusicCover-Enhanced)** 的扩展使用。单独安装，或者搭配其他版本的 HyperMusicCover，都不会生效。

## 功能

| | |
| --- | --- |
| 🎬 **Canvas 背景** | Spotify 为当前歌曲准备的循环短视频，会在锁屏播放器后面播放，就像在 Spotify 应用里一样。视频就绪后，大封面会收回媒体播放器 |
| 🌫️ **模糊与暗化** | 打开大封面或歌词时，视频会平滑地变模糊、变暗，内容依然清楚好读 |
| 🕐 **玻璃时钟** | 锁屏时钟的玻璃效果模糊的是动态视频，而不是壁纸（仅 TextureView） |
| 💊 **收起播放器** | 播放器收成胶囊时，可选择让 Canvas 继续播放 |
| ⏸️ **智能暂停** | 音乐暂停或进入密码界面时一起停下，息屏显示时停在当前画面，更省电 |
| 💾 **小缓存** | 最多保留 10 个视频（不超过 200 MB），听过的专辑马上就能显示 |
| ⚙️ **两种渲染器** | 默认用 TextureView；带 GPU 模糊的 OpenGL ES 也可以试，但还在实验阶段 |

歌曲没有 Canvas 时，照常显示封面背景。

## 安装

**要求：** 已 Root 的 HyperOS 4（Android 15+）、LSPosed 和 HyperMusicCover-Enhanced。

1. 在 HyperMusicCover-Enhanced 中进入 **Extensions → HyperCanvas → Download**。
2. 点击 **Request hook permissions**，在 LSPosed 中勾选 Spotify 和 SystemUI。
3. 点击 **Restart hooks to finish setup**，然后开启 Canvas。
4. 在 Spotify 中播放带 Canvas 的歌曲，然后锁屏。

设置全部在 HyperMusicCover-Enhanced 里。只要开着 **Use wallpaper background（使用壁纸背景）**，Canvas 就会保持暂停。

## 构建

```sh
./gradlew assembleRelease
```

需要 Android SDK 37。APK 要用 HyperMusicCover-Enhanced 的签名（`keystore.properties`），换成别的签名，两个应用就无法通信。

## 状态

仍在实验阶段，目前只在 Xiaomi 17 Pro 上测试过，其他机型和其他 Spotify 版本的表现可能不一样。

## 致谢

OpenGL ES 渲染器最初来自 [puhboo 的 HyperCanvas 实现](https://github.com/puhboo/HyperCanvas/commit/4c9fa0a0e7aa1883e41c50aece308be11be0f270)。

支持开发：[Ko-fi](https://ko-fi.com/yzc26623)（国际）· [爱发电](https://afdian.com/a/yzc26623)（中国大陆）· 许可证：[AGPL-3.0](LICENSE)
