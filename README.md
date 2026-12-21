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
- **21 settings checked:** radios and location, screen lock and encryption, device name, voice assistant, advertising ID…
- **Direct access to settings:** open the right screen, with what to do for your Android version. You decide every change.
- **A discreet icon:** the app can look like a weather, clock, calculator, flashlight or compass app.
- **English, French, Spanish and Italian,** following the language of the phone.

## Privacy

- **No `INTERNET` permission:** no data can leave the phone. No account, no ads, no SDK, no telemetry.
- **Normal permissions only,** to read the state of the settings.
- **Almost nothing stored:** the SHA-256 fingerprint of a checked device name, whether you know the Lockdown gesture, whether the tour was offered and, after a crash, the error report until you send or dismiss it. Cloud backup is off.
- **Feedback and crash reports** go through your own email app, only when you choose to send them.

## Contributing

Help is welcome.

- **Report a bug or suggest an idea:** [open an issue](https://github.com/Protest-Mode/protest-mode/issues).
- **Improve a translation:** app texts are in `app/src/main/res/values-*/strings.xml`, store texts in `fastlane/metadata/android/`. The names of Android settings quoted in the texts come from AOSP: they are listed in `config/aosp-labels.toml` and copied by `scripts/aosp-labels.py`, every month.
- **Change the code:** open the project in Android Studio, or build it from a terminal:

```sh
./gradlew assembleDebug                             # build the app
./gradlew ktlintCheck lintDebug testDebugUnitTest   # check and test before a pull request
```

Every pull request is checked automatically.

## Credits

Logo (`art/logo.svg`) by the project; the English, Spanish and Italian variants use BentonSans Comp Bold, a commercial font that is not distributed. Store feature graphic: public domain photo (CC0, rawpixel no. 3336870).

## License

[GNU GPL v3 or later](LICENSE).
