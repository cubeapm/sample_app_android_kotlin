# New Relic Instrumentation

This branch contains code for New Relic instrumentation: the [New Relic Android agent](https://docs.newrelic.com/docs/mobile-monitoring/new-relic-mobile-android/get-started/introduction-new-relic-mobile-android/) in the app, and the [New Relic Node.js agent](https://docs.newrelic.com/docs/apm/agents/nodejs-agent/getting-started/introduction-new-relic-nodejs/) in the backend, both sending data to CubeAPM.

CubeAPM works with New Relic agents as described in [using CubeAPM with New Relic agents](https://docs.cubeapm.com/instrumentation#using-cubeapm-with-new-relic-agents).

## Configuration

1. In CubeAPM, open **Mobile > Settings > Apps** and click **Add App**. Enter a name (the service name the app's data is stored under) and an environment, and paste a new CubeAPM license key. Each app needs a license key of its own.
2. Copy [local.properties.example](local.properties.example) to `local.properties` and set:
   - `newrelic.appToken`: the license key from step 1.
   - `newrelic.collectorAddress`: the domain name of your CubeAPM server, e.g. `cubeapm.example.com`. The agent sends data to `https://<collectorAddress>:443`.
3. In [docker-compose.yml](docker-compose.yml), set `NEW_RELIC_HOST` to the same domain name, then run `make backend` again.
4. Run `make run`.

For testing, **ngrok** can be used to obtain `newrelic.collectorAddress` with HTTPS support. Run `ngrok http 3130` to create a tunnel and use the domain name provided by ngrok for both `newrelic.collectorAddress` and `NEW_RELIC_HOST`.

## What gets sent

| Data                | How                                                                                                                                                                  |
| ------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Network requests    | Automatic: the agent's Gradle plugin instruments OkHttp. Failed requests (`http-timeout`, `http-unreachable`) are sent too.                                          |
| Distributed traces  | Automatic: the agent adds `traceparent` and `newrelic` headers to requests, so a checkout shows the app's request, the backend's `/checkout` and its call to `/payments/authorize` in one trace. |
| Handled exceptions  | `NewRelic.recordHandledException()` in [Shop.kt](app/src/main/java/com/cubeapm/cubeshop/android/kotlin/Shop.kt) (failed checkout) and [Scenarios.kt](app/src/main/java/com/cubeapm/cubeshop/android/kotlin/Scenarios.kt). |
| Crashes             | Automatic. The report is sent when the app is launched again.                                                                                                        |
| ANRs                | Automatic, when the app is closed from the ANR dialog. The report is sent when the app is launched again.                                                            |
| Logs                | Automatic: the Gradle plugin sends `android.util.Log` calls as logs. `NewRelic.logAttributes()` sends a log with attributes of its own (`logs` scenario).               |
| User id             | `NewRelic.setUserId()` on sign-in and sign-out. Changing the user starts a new session.                                                                               |
| Custom events       | `NewRelic.recordCustomEvent("Purchase", ...)` after a successful checkout.                                                                                           |
| Breadcrumbs         | `NewRelic.recordBreadcrumb("addToCart", ...)`. The agent also records a breadcrumb for each screen shown.                                                             |
| Sessions            | Automatic. A session ends when the app goes to the background.                                                                                                       |

## Things to know

- The agent sends data once a minute, and when the app goes to the background. Press Home (`make background`) and wait about a minute before force-stopping the app; force-stopping it earlier loses the requests not sent yet.
- The agent's Gradle plugin version 7.8.6 supports Android Gradle Plugin versions up to 9.4.0, which is why this project uses AGP 9.4.0. Newer versions build, with a warning.
- The license key is built into the app, as New Relic's application tokens are. Use a license key for this app only.

## Troubleshooting

If the app does not show up in CubeAPM, check the agent's logs:

```shell
adb logcat -s newrelic
```

For more detail, add `.withLogLevel(AgentLog.DEBUG)` (from `com.newrelic.agent.android.logging.AgentLog`) before `.start(this)` in [SampleApplication.kt](app/src/main/java/com/cubeapm/cubeshop/android/kotlin/SampleApplication.kt).

For the backend, uncomment `NEW_RELIC_LOG=stdout` in [docker-compose.yml](docker-compose.yml) and run `docker compose logs backend`.

---

# Android Kotlin Instrumentation

This is a sample app to demonstrate how to instrument an Android app written in Kotlin (Jetpack Compose) with **New Relic**, sending the data to [CubeAPM](https://cubeapm.com). It is a small shop, CubeShop, that talks to a bundled backend, plus a Scenarios screen that triggers each case mobile monitoring should show: slow and failed requests, handled exceptions, crashes, ANRs, logs, and more.

The code is organized into multiple branches. The main branch has the app without any instrumentation. Other branches then build upon the main branch to add specific instrumentations as below:

| Branch                                                                           | Instrumentation | Code changes for instrumentation                                                                    |
| -------------------------------------------------------------------------------- | --------------- | --------------------------------------------------------------------------------------------------- |
| [main](https://github.com/cubeapm/sample_app_android_kotlin/tree/main)           | None            | -                                                                                                   |
| [newrelic](https://github.com/cubeapm/sample_app_android_kotlin/tree/newrelic)   | New Relic       | [main...newrelic](https://github.com/cubeapm/sample_app_android_kotlin/compare/main...newrelic)     |

# Setup

You need:

- [Android Studio](https://developer.android.com/studio), or JDK 17 or later and the Android SDK for command-line builds.
- An Android emulator or a device connected over USB with USB debugging on.
- [Docker](https://docs.docker.com/get-docker/) to run the backend.

Clone this repository and go to the project directory. Then run the following commands:

```shell
# Start the backend on port 8000
make backend

# Start an emulator (or connect a device), then build, install and launch the app
make run
```

`make run` also runs `adb reverse tcp:8000 tcp:8000`, which lets the app reach the backend at `http://localhost:8000` on both emulators and USB devices. Run `make run` again after restarting the emulator or reconnecting the device.

To work in Android Studio instead, open the project directory, run `make backend` and `adb reverse tcp:8000 tcp:8000`, and press Run.

Run `make help` to list all the commands.

# What is in the app

| Screen    | What it does                                                                                 |
| --------- | -------------------------------------------------------------------------------------------- |
| Shop      | Lists products (`GET /products`). Tap one to open it (`GET /products/{id}`).                 |
| Cart      | Checks out (`POST /checkout`). The backend then calls its own payments endpoint.             |
| Account   | Signs in with any username.                                                                  |
| Scenarios | Runs each scenario below.                                                                    |

## Scenarios

Every scenario can be run from the Scenarios screen, or from the command line with a deep link:

```shell
make scenario S=http-server-error
# which runs
adb shell am start -a android.intent.action.VIEW -d "cubeshop-android-kotlin://scenario/http-server-error" com.cubeapm.cubeshop.android.kotlin
```

| Id                  | What happens                                                                         |
| ------------------- | ------------------------------------------------------------------------------------ |
| `http-success`      | `GET /products` returns 200.                                                         |
| `http-not-found`    | `GET /products/999` returns 404.                                                     |
| `http-server-error` | `GET /status/500` returns 500.                                                       |
| `http-slow`         | `GET /delay/3000` returns 200 after 3 seconds.                                       |
| `http-timeout`      | `GET /delay/15000`; the app gives up after 5 seconds.                                |
| `http-unreachable`  | `GET http://unreachable.invalid/` fails to resolve the host.                         |
| `checkout-success`  | Buys Espresso Beans. The backend calls its payments endpoint, then returns 200.      |
| `checkout-failure`  | Buys the sold-out Limited Edition Mug. The backend returns 409 and the app handles it. |
| `sign-in`           | Signs in as `demo-user`.                                                             |
| `logs`              | Writes one log at each level: debug, info, warning, error.                           |
| `handled-exception` | Catches a `NumberFormatException`.                                                   |
| `crash`             | Throws an exception on the main thread, so the app crashes.                          |
| `anr`               | Blocks the main thread for 30 seconds. Touch the screen during that time to get the ANR dialog, then choose Close app. `make anr` does all of this. |

# Backend

The [backend](backend/server.js) is a small Express app, started by `make backend` (`docker compose up`). Besides the shop API it has endpoints that return a chosen outcome, which the scenarios use:

| Endpoint                 | Response                                    |
| ------------------------ | ------------------------------------------- |
| `GET /status/{code}`     | Responds with that status code.             |
| `GET /delay/{ms}`        | Responds with 200 after that many ms.       |

To run it without Docker: `cd backend && npm install && npm start`.

# Project layout

```
app/src/main/java/com/cubeapm/cubeshop/android/kotlin/
  SampleApplication.kt   Application class
  MainActivity.kt        Single activity; handles cubeshop-android-kotlin://scenario/<id> deep links
  Api.kt                 HTTP client for the backend (OkHttp)
  Shop.kt                Signed-in user, cart, checkout
  Scenarios.kt           The scenarios and what each one does
  ui/                    Compose screens
backend/                 Express backend
scripts/anr.sh           Produces a real ANR (make anr)
```

# Contributing

Please feel free to raise PR for any enhancements - additional scenarios, library version updates, documentation updates, etc.
