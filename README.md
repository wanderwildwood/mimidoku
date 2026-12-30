<img src="screenshots/icon-512.png" width="96" alt="">

# Audio Reader

An audiobook player: choose a folder and that is your library. For the [Mudita Kompakt](https://mudita.com/products/kompakt/) and other E Ink devices with Android 9 or later.

| | | | |
|---|---|---|---|
| ![The library](screenshots/1-library.png) | ![The player](screenshots/2-player.png) | ![The chapter list](screenshots/3-chapters.png) | ![Settings](screenshots/4-settings.png) |

## Features

- **Your folders:** books, authors and series are read from how you filed them.
- **Your place:** kept in every book, with chapters from the files' own marks.
- **Listening:** playback speed and a sleep timer you can shake to extend.
- **Notes:** bookmarks and notes, saved as Markdown if you like.
- **Your server:** read from Audiobookshelf or a Nextcloud folder.
- **Free books:** turn on LibriVox to find and play public-domain audiobooks.
- **With other apps:** show the book in Glance, or open it from Shelf.

Everything it does, in detail: [the guide](docs/GUIDE.md).

## Install

Download [mimidoku.apk](https://github.com/wanderwildwood/mimidoku/releases/latest/download/mimidoku.apk) and open it on the phone. For updates, use [InkWell](https://github.com/kongeskog/inkwell) or [Obtainium](https://github.com/ImranR98/Obtainium).

## Privacy

No analytics and no crash reports. The app goes online only for your own server or Nextcloud, and for LibriVox and the Internet Archive if you turn LibriVox on. The full list is in the [privacy policy](PRIVACY.md).

## Building

```
./gradlew assembleRelease
```

Without a signing key of your own in `signing/`, the APK comes out unsigned.

## Credits and license

Written from scratch. Playback by [Media3](https://developer.android.com/media/media3); Media3, AndroidX, Compose and Room are Apache-2.0. The Lato typeface is under the SIL Open Font License 1.1 (`LICENSES/OFL-1.1.txt`). Free audiobooks are read by [LibriVox](https://librivox.org) volunteers.

[GPL-3.0-only](LICENSE). Questions and ideas: [Discord](https://discord.gg/UMW8yJg7dQ).
