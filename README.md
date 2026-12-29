<p align="center"><strong>English</strong> · <a href="README.zh-CN.md">简体中文</a></p>

<div align="center">
  <img src="docs/images/app-icon.png" alt="HyperCanvas app icon" width="128" height="128" />
  <h1>HyperCanvas</h1>
  <p><strong>Bring Spotify Canvas to the HyperOS 4 lock screen</strong></p>
  <p>
    <a href="https://github.com/Lewewe/HyperCanvas/releases"><img alt="Download" src="https://img.shields.io/github/v/release/Lewewe/HyperCanvas?include_prereleases&amp;style=flat-square&amp;label=Download&amp;color=f38caf" /></a>
    <a href="https://t.me/HyperMusicCoverEnhanced"><img alt="Official Telegram group" src="https://img.shields.io/badge/Telegram-Official_group-26A5E4?style=flat-square&amp;logo=telegram" /></a>
    <a href="https://t.me/HyperMusicCoverEnhancedChannel"><img alt="Official Telegram channel" src="https://img.shields.io/badge/Telegram-Official_channel-26A5E4?style=flat-square&amp;logo=telegram" /></a>
    <a href="LICENSE"><img alt="License AGPL-3.0" src="https://img.shields.io/badge/License-AGPL--3.0-ffaaa3?style=flat-square" /></a>
    <a href="https://github.com/Lewewe/HyperCanvas">
    <img src="https://img.shields.io/github/stars/Lewewe/HyperCanvas?style=for-the-badge&logo=github&label=Star&color=yellow" alt="Star on GitHub">
    </a>
  </p>
</div>

> [!IMPORTANT]
> HyperCanvas only works as an extension of **[HyperMusicCover-Enhanced](https://github.com/Lewewe/HyperMusicCover-Enhanced)**. On its own, or with any other HyperMusicCover build, it does nothing.

## Features

| | |
| --- | --- |
| 🎬 **Canvas background** | The looping video Spotify made for the current track plays behind the lock screen player, just like in the Spotify app. When a video is ready, the big cover art folds into the media player |
| 🌫️ **Blur & dim** | Open the big cover art or the lyrics and the video blurs and darkens smoothly, so they stay easy to read |
| 🕐 **Glass clock** | The lock screen clock's glass blurs the moving video instead of the wallpaper (TextureView only) |
| 💊 **Collapsed player** | Choose to keep Canvas playing when the media player shrinks to the capsule |
| ⏸️ **Smart pause** | Stops when the music stops or the password screen comes up, and holds a still frame on the AOD to save battery |
| 💾 **Small cache** | Keeps up to 10 videos (200 MB at most), so what you replayed shows right away |
| ⚙️ **Two renderers** | TextureView by default. OpenGL ES with GPU blur is there to try, but still experimental |

A track with no Canvas just keeps the usual artwork background.

## Install

**Requires:** rooted HyperOS 4 (Android 15+), LSPosed and HyperMusicCover-Enhanced.

1. In HyperMusicCover-Enhanced, open **Extensions → HyperCanvas → Download**.
2. Tap **Request hook permissions** and enable Spotify and SystemUI in LSPosed.
3. Tap **Restart hooks to finish setup**, then turn on Canvas.
4. Play a track with a Canvas in Spotify, then lock the screen.

Every setting is in HyperMusicCover-Enhanced. While **Use wallpaper background** is on, Canvas stays paused.

## Build

```sh
./gradlew assembleRelease
```

You'll need Android SDK 37. Sign the APK with HyperMusicCover-Enhanced's key (`keystore.properties`). With any other key, the two apps can't talk to each other.

## Status

Still experimental. It's been tested on a Xiaomi 17 Pro, so other phones and other Spotify versions may not behave the same way.

## Credits

The OpenGL ES renderer started from [puhboo's HyperCanvas work](https://github.com/puhboo/HyperCanvas/commit/4c9fa0a0e7aa1883e41c50aece308be11be0f270).

Support development: [Ko-fi](https://ko-fi.com/yzc26623) (international) · [Afdian](https://afdian.com/a/yzc26623) (mainland China) · License: [AGPL-3.0](LICENSE)
