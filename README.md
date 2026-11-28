<p align="center"><strong>English</strong> · <a href="README.zh-CN.md">简体中文</a></p>

<div align="center">
  <img src="docs/images/app-icon.png" alt="HyperCanvas app icon" width="128" height="128" />
  <h1>HyperCanvas</h1>
  <p><strong>Your Spotify track's Canvas video, playing behind the HyperOS 4 lock screen.</strong></p>
  <p>
    <a href="https://github.com/Lewewe/HyperCanvas/releases"><img alt="Download" src="https://img.shields.io/github/v/release/Lewewe/HyperCanvas?include_prereleases&amp;style=flat-square&amp;label=Download&amp;color=f38caf" /></a>
    <a href="https://t.me/HyperMusicCoverEnhanced"><img alt="Official Telegram group" src="https://img.shields.io/badge/Telegram-Official_group-26A5E4?style=flat-square&amp;logo=telegram" /></a>
    <a href="https://t.me/HyperMusicCoverEnhancedChannel"><img alt="Official Telegram channel" src="https://img.shields.io/badge/Telegram-Official_channel-26A5E4?style=flat-square&amp;logo=telegram" /></a>
    <a href="LICENSE"><img alt="License AGPL-3.0" src="https://img.shields.io/badge/License-AGPL--3.0-ffaaa3?style=flat-square" /></a>
  </p>
</div>

> [!IMPORTANT]
> HyperCanvas only works as an extension of **[HyperMusicCover-Enhanced](https://github.com/Lewewe/HyperMusicCover-Enhanced)**. On its own, or with any other HyperMusicCover build, it does nothing.

## Features

| | |
| --- | --- |
| 🎬 **Canvas background** | The looping video Spotify shows for the current track plays behind the lock screen player |
| 🌫️ **Blur & dim** | Opening the big cover art or the lyrics blurs and darkens the video smoothly |
| ⏸️ **Smart pause** | Stops when the music stops or the password screen comes up, and holds a still frame on the AOD |
| 💾 **Small cache** | No more than three videos are kept on the phone |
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

License: [AGPL-3.0](LICENSE)
