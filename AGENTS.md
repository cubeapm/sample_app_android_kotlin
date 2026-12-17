# Notes for coding agents

This file is for automated agents driving the sample app. See README.md for the full description.

## Run the app

Requires Docker, an Android SDK (`ANDROID_HOME`), JDK 17 or later, and a booted emulator or a USB device (`adb devices`).

```shell
make backend   # backend on localhost:8000; check with: curl localhost:8000/health
make run       # builds, installs, sets up adb reverse for port 8000, launches the app
```

If `make run` reports `SDK location not found`, set `ANDROID_HOME` (usually `~/Library/Android/sdk` on macOS, `~/Android/Sdk` on Linux).

## Run scenarios without the UI

```shell
make scenario S=<id>
```

Ids are listed in README.md (section Scenarios). The app shows the outcome in a snackbar and logs it under the tag `CubeShop`:

```shell
adb logcat -d -s CubeShop
```

Scenarios that end the process:

- `crash`: the app crashes. Launch it again with `make run` or `adb shell am start -n com.cubeapm.cubeshop.android.kotlin/.MainActivity`.
- `anr`: use `make anr`, not `make scenario S=anr`. A blocked main thread becomes an ANR only when input arrives; the script sends a key press, waits for the ANR dialog and chooses Close app. Relaunch the app afterwards so the report is sent.

## UI automation

Every control has a Compose test tag, exposed as a resource id: `tab-products`, `tab-cart`, `tab-account`, `tab-scenarios`, `product-<id>`, `add-to-cart`, `checkout`, `checkout-status`, `username`, `sign-in`, `sign-out`, `scenario-<id>`.
