# MuseRooms (Android 6.0 / API 23 Adaptation)

Unified workspace adapting [muserooms/android](https://github.com/muserooms/android), [muserooms/muse-gadget-android](https://github.com/muserooms/muse-gadget-android), and [muserooms/echo](https://github.com/muserooms/echo) to support **Android 6.0 (API 23)+** devices while keeping full compatibility with Echo Show 5 (LineageOS 18.1 / API 30+).

## Repository Layout

- `muse-gadget-android/` — Core Muse protocol, audio, Opus (native API 23 fallback for API < 29), and Hey Muse wake-word SDK (`minSdk = 23`).
- `android/` — MuseRooms Android kiosk app (`minSdk = 23`, core library desugaring, `compat/` layer, ISRG Root X1/X2 trust fallback for Android < 7.1.1).
- `echo/` — Kiosk setup scripts (`setup-kiosk.sh` / `setup-kiosk.ps1`) with `--android6` / `-Android6` generic Android 6.0+ rootless kiosk mode.

## Automated Build (GitHub Actions)

Every push to `main` (or manual dispatch of **Build MuseRooms Android 6.0**) runs:
1. `echo` shellcheck and automated test suites (`test_setup.py`, `test_calls.py`, `test_calls_device.py`).
2. NDK API 23 builds for `libmuse_opus.so` and `libmuse_wakeword.so` (`armeabi-v7a` and `arm64-v8a`) plus ELF symbol/API verification.
3. SDK and App unit tests, Android Lint, and APK packaging (`app-debug.apk` & `app-release-unsigned.apk`).

Download the packaged artifact `muserooms-android6-bundle` from the Actions run page, then set up a generic Android 6.0+ device with:

```sh
sh echo/scripts/setup-kiosk.sh --android6 path/to/muse-rooms-android6-debug.apk
```
