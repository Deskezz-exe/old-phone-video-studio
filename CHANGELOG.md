# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- Debian runs inside the app with proot; no root access and no Termux required.
- One-tap installation of the video tools (Node.js, Chromium, FFmpeg, opencode and HyperFrames): checks
  the device first, goes on in the background and continues after a lost connection or a restart.
- Developer mode can run commands in Debian, check that Linux programs work on the device, time a test
  render and copy the log.

## [0.1.0-alpha.3] - 2026-12-12

### Changed

- The app checks for updates each time it is opened instead of once a day.

### Added

- A switch in Settings to turn automatic update checks off.

## [0.1.0-alpha.2] - 2026-12-12

### Added

- The update dialog links to the release page on GitHub.

## [0.1.0-alpha.1] - 2026-12-11

### Added

- README, GPL-3.0 license and branding assets.
- Android app skeleton: Kotlin, Jetpack Compose, Material 3, arm64-v8a only, Android 8.0+.
- Dark theme in the logo colours, adaptive and themed launcher icon, notification icon, splash screen.
- Placeholder screens: onboarding, environment install, chat, settings and a hidden developer mode
  (tap the version in settings seven times).
- Layouts adapt to tablets and landscape orientation.
- CI: builds a debug APK, runs unit tests and lint on every pull request.
- In-app updates: the app checks GitHub Releases once a day and from Settings, shows what changed,
  downloads the new APK, verifies its SHA-256 checksum and hands it to the Android installer.
  Alpha builds are offered alpha releases too; stable builds only stable ones.
- Release workflow: a `v*` tag builds a signed APK, publishes it with its `.sha256` checksum and the
  changelog section as a GitHub release (a pre-release for alpha, beta and rc versions).
- Debug builds get their own application id, so they can be installed next to a release build.

[Unreleased]: https://github.com/Deskezz-exe/old-phone-video-studio/compare/v0.1.0-alpha.3...HEAD
[0.1.0-alpha.3]: https://github.com/Deskezz-exe/old-phone-video-studio/compare/v0.1.0-alpha.2...v0.1.0-alpha.3
[0.1.0-alpha.2]: https://github.com/Deskezz-exe/old-phone-video-studio/compare/v0.1.0-alpha.1...v0.1.0-alpha.2
[0.1.0-alpha.1]: https://github.com/Deskezz-exe/old-phone-video-studio/releases/tag/v0.1.0-alpha.1
