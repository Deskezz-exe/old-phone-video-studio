<p align="center">
  <img src="branding/logo-transparent.png" alt="Old Phone Video Studio logo" width="160">
</p>

<h1 align="center">Old Phone Video Studio</h1>

<p align="center">
  Make short videos on your Android phone by chatting with an AI agent.<br>
  <a href="#русский">Читать на русском</a>
</p>

> **Status:** early development. Test builds (alpha) are published, but the app can't make videos yet.

## What it is

Old Phone Video Studio is an Android app that turns a phone into a small video studio. You describe the video you want in a chat, an AI agent edits it, and the finished MP4 appears in the phone's gallery.

You don't need a computer or a terminal. The app sets up everything it needs on the phone itself.

## How it works

- The app runs a small Linux environment (Debian via proot) inside its own storage. No root and no Termux required.
- The environment includes Node.js, Chromium, FFmpeg, the [opencode](https://opencode.ai) agent and [HyperFrames](https://github.com/heygen-com/hyperframes), which renders videos from HTML.
- The app talks to the agent through its local HTTP API and shows the conversation as a regular chat.
- Finished videos are saved to `Movies/Old Phone Video Studio`.

## Requirements

- Android 8.0 or newer on a 64-bit ARM device (arm64-v8a)
- Several gigabytes of free storage for the environment

## Install and update

Download the latest `.apk` from [Releases](https://github.com/Deskezz-exe/old-phone-video-studio/releases) and open it on the phone. Android will ask you to allow installing apps from your browser or file manager.

Each release also has a `.sha256` file with the checksum of the APK.

Each time it is opened, the app checks for a new version and offers to update itself. You can turn this off or check by hand in Settings → Updates. Alpha builds also receive other alpha builds; stable builds only receive stable releases.

## Build

You need JDK 17, the Android SDK and Python 3.

```sh
python3 tools/fetch-proot.py
./gradlew assembleDebug
```

The first command downloads prebuilt [proot](https://github.com/termux/proot) (GPL-2.0), [talloc](https://talloc.samba.org) (LGPL-3.0) and [libandroid-shmem](https://github.com/termux/libandroid-shmem) (BSD) from the [Termux package repository](https://github.com/termux/termux-packages), where their sources and build recipes are available.

## License

Copyright © 2026 Deskezz-exe

Released under the GNU General Public License v3.0, see [LICENSE](LICENSE). If you distribute this app or a modified version of it, keep the author credit and publish the source code under the same license.

---

## Русский

**Old Phone Video Studio** — Android-приложение, которое превращает телефон в маленькую видеостудию. Вы пишете в чат, какое видео нужно, ИИ-агент его монтирует, а готовый MP4 появляется в галерее телефона.

Компьютер и терминал не нужны: всё необходимое приложение ставит на телефон само.

> **Статус:** ранняя разработка. Тестовые сборки (alpha) уже выходят, но монтировать видео приложение пока не умеет.

### Как это работает

- Приложение разворачивает внутри своей папки небольшое Linux-окружение (Debian через proot). Root и Termux не нужны.
- В окружении есть Node.js, Chromium, FFmpeg, агент [opencode](https://opencode.ai) и [HyperFrames](https://github.com/heygen-com/hyperframes), который рендерит видео из HTML.
- Приложение общается с агентом через его локальный HTTP API и показывает переписку как обычный чат.
- Готовые видео сохраняются в `Movies/Old Phone Video Studio`.

### Требования

- Android 8.0 или новее, 64-битный ARM (arm64-v8a)
- Несколько гигабайт свободного места под окружение

### Установка и обновления

Скачайте свежий `.apk` со страницы [Releases](https://github.com/Deskezz-exe/old-phone-video-studio/releases) и откройте его на телефоне. Android попросит разрешить установку приложений из браузера или файлового менеджера.

К каждому релизу приложен файл `.sha256` с контрольной суммой APK.

При каждом запуске приложение проверяет, есть ли новая версия, и предлагает обновиться само. Автопроверку можно выключить или проверить вручную: Настройки → Обновления. Alpha-сборки получают и другие alpha-сборки, стабильные — только стабильные релизы.

### Лицензия

© 2026 Deskezz-exe

GNU General Public License v3.0, см. [LICENSE](LICENSE). Если вы распространяете приложение или его изменённую версию, сохраняйте указание автора и публикуйте исходный код под той же лицензией.
