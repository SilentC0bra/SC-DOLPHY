# SC Dolphy

**SC Dolphy** is a fork of [Dolphy](https://github.com/unvoiddd/Dolphy-App) — an Android multi-tool for
wireless protocol research: infrared, Bluetooth/BLE, NFC, local network tools, device emulation and a
plugin system. No root required for most modules.

This fork is maintained by [SilentC0bra](https://github.com/SilentC0bra).

## What changed in this fork

Only the identity of the app changed. Every feature, module and plugin API of the original is kept.

- **App name:** SC Dolphy (package `com.silentcobra.scdolphy`, installs next to the original Dolphy).
- **Icon:** new SC monogram icon on the navy background.
- **Theme:** dark navy background with cyan accent as the default look, instead of the orange default.
  The other accent colors and the theme picker are still there, unchanged.
- **Release signing:** this fork is signed with its own release key.
- **Build:** GitHub Actions workflow (`.github/workflows/build-release.yml`) that runs the unit tests
  and builds a signed release APK.

Everything else — the tool set, the plugin runtime, the languages, the settings — comes from upstream
Dolphy 2.8 sources.

## Based on

- Original project: Dolphy by [unvoiddd](https://github.com/unvoiddd) — GNU GPL v3.
- Base version: **Dolphy 2.8**, from the official source archive published by the author on the
  [Dolphy Telegram channel](https://t.me/Dolphy_app_official) on 12 December 2026 (the author's GitHub
  account was suspended, so the repository is not reachable there).

## License

GNU General Public License v3.0 — see [LICENSE](LICENSE). This fork stays under GPL-3.0, keeps the
original attribution, and its source stays public. Bundled third-party collections (for example
Flipper-IRDB) keep their own licenses and notices.

## Build

Kotlin + Jetpack Compose, Gradle 8.11.1, Android Gradle Plugin 8.9.1, Chaquopy with Python 3.11.
Compiles against SDK 36, targets SDK 36, minimum Android 8.0 (API 26).

Use JDK 17 and the Android SDK 36. From the project root:

```
gradle :app:testDebugUnitTest :app:assembleRelease
```

Outputs: `app/build/outputs/apk/release/app-release.apk`.

## Safety

Some modules in this app interfere with other devices (IR jammer, BLE advertising spam, Bluetooth
stress tools, LAN chaos). Use them only on devices and networks you own or are explicitly authorised
to test. Jamming or disrupting third-party devices is illegal in most countries.
