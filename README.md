<div align="center">

<img src="fastlane/metadata/android/en-US/images/icon.png" width="96" alt="">

# Protest Mode

Get your phone ready for a protest: limit tracking and protect your anonymity.

<a href="https://play.google.com/store/apps/details?id=app.protestmode"><img src="https://img.shields.io/badge/Get_it_on-Google_Play-FDD25B?logo=googleplay&style=for-the-badge&labelColor=000000" height="40" alt="Get it on Google Play"></a>
<a href="https://github.com/Protest-Mode/protest-mode/releases/latest"><img src="https://img.shields.io/github/v/release/Protest-Mode/protest-mode?label=Download%20APK&logo=android&logoColor=white&style=for-the-badge&color=FDD25B&labelColor=000000" height="40" alt="Download APK"></a>

[![CI](https://github.com/Protest-Mode/protest-mode/actions/workflows/ci.yml/badge.svg)](https://github.com/Protest-Mode/protest-mode/actions/workflows/ci.yml)
![Android 6.0+](https://img.shields.io/badge/Android-6.0%2B-3DDC84?logo=android&logoColor=white)
[![License: GPL v3+](https://img.shields.io/badge/license-GPL--3.0--or--later-blue)](LICENSE)

[Screenshots](fastlane/metadata/android/en-US/images/phoneScreenshots/) · [Privacy policy](PRIVACY.md) · [Report an issue](https://github.com/Protest-Mode/protest-mode/issues)

</div>

## Features

- **Your protection at a glance:** exposed, partially protected or discreet.
- **20 settings checked:** radios and location, screen lock and encryption, device name, voice assistant…
- **Direct access to settings:** open the right screen, with what to do for your Android version. You decide every change.
- **A discreet icon:** the app can look like a weather, clock, calculator, flashlight or compass app.
- **English, French, Spanish and Italian,** following the language of the phone.

## Privacy

- **No `INTERNET` permission:** no data can leave the phone. No account, no ads, no SDK, no telemetry.
- **Normal permissions only,** to read the state of the settings.
- **Almost nothing stored:** the SHA-256 fingerprint of a checked device name and, after a crash, the error report until you send or dismiss it. Cloud backup is off.
- **Feedback and crash reports** go through your own email app, only when you choose to send them.

<details>
<summary>Full list of permissions</summary>

`ACCESS_WIFI_STATE`, `ACCESS_NETWORK_STATE`, `BLUETOOTH` (API ≤ 30), `BLUETOOTH_ADMIN` (API ≤ 32), `NFC`, `USE_FINGERPRINT` (API ≤ 28), `USE_BIOMETRIC`, `QUERY_ADVANCED_PROTECTION_MODE`.

AndroidX also adds `app.protestmode.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, an internal signature permission that only lets the app itself reach its own receivers. It grants no access.

</details>

<details>
<summary>Development</summary>

Requirements: macOS, Android SDK (`~/Library/Android/sdk`, platform 37), JDK 17 or 21 (the one bundled with Android Studio is detected automatically).

Scripts that act on a device never pick one implicitly: name it with `ANDROID_SERIAL=<serial number>` (given by `adb devices`). They refuse any device other than a phone or a tablet, and refuse to start when several devices are connected.

```sh
scripts/build.sh       # ktlint, lint, unit tests, debug APK
scripts/test.sh        # all of the above; + instrumented tests if ANDROID_SERIAL names a phone
scripts/install.sh     # installs and launches the debug build (ANDROID_SERIAL required)
scripts/update-deps.sh # after a dependency update: regenerates and compares the checksums
scripts/audit.sh       # checks the release APK (permissions, components, network code)
scripts/icons.sh       # regenerates the icons of each language from art/logo.svg (local BentonSans font required)
```

Every push is checked by [GitHub Actions](.github/workflows/ci.yml). Pushing a `v*` tag builds, audits and signs the app, publishes it to Google Play (production, `scripts/play-publish.py`), then attaches the APK to a [GitHub release](https://github.com/Protest-Mode/protest-mode/releases). A tag with a suffix (`v1.2.0-rc.1`) only makes a GitHub pre-release.

</details>

## Credits

Logo (`art/logo.svg`) by the project; the English, Spanish and Italian variants use BentonSans Comp Bold, a commercial font that is not distributed. Store feature graphic: public domain photo (CC0, rawpixel no. 3336870).

## License

[GNU GPL v3 or later](LICENSE).
