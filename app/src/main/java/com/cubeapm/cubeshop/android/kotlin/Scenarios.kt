package com.cubeapm.cubeshop.android.kotlin

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.newrelic.agent.android.NewRelic

/**
 * Everything the app can be asked to do on purpose, to show how each case looks
 * in CubeAPM. Each scenario can be run from the Scenarios tab or with a deep
 * link: cubeshop-android-kotlin://scenario/<id> (see README).
 */
enum class Scenario(val id: String, val title: String, val description: String) {
    HTTP_SUCCESS("http-success", "Successful request", "GET /products: 200."),
    HTTP_NOT_FOUND("http-not-found", "Not found", "GET /products/999: 404."),
    HTTP_SERVER_ERROR("http-server-error", "Server error", "GET /status/500: 500."),
    HTTP_SLOW("http-slow", "Slow request", "GET /delay/3000: 200 after 3 s."),
    HTTP_TIMEOUT("http-timeout", "Timeout", "GET /delay/15000; the app gives up after 5 s."),
    HTTP_UNREACHABLE("http-unreachable", "Unreachable host", "GET http://unreachable.invalid: DNS fails."),
    CHECKOUT_SUCCESS("checkout-success", "Checkout", "Buys Espresso Beans: backend calls payments."),
    CHECKOUT_FAILURE("checkout-failure", "Failed checkout", "Buys the sold-out mug: 409, handled exception."),
    SIGN_IN("sign-in", "Sign in", "Signs in as demo-user."),
    LOGS("logs", "Logs", "Writes one log at each level."),
    HANDLED_EXCEPTION("handled-exception", "Handled exception", "Catches a NumberFormatException."),
    CRASH("crash", "Crash", "Throws on the main thread. The report is sent on the next launch."),
    ANR("anr", "ANR", "Blocks the main thread for 30 s. Tap the screen, then choose Close app.");

    companion object {
        fun fromId(id: String?): Scenario? = entries.firstOrNull { it.id == id }
    }
}

object ScenarioRunner {
    /** Runs a scenario and returns a short description of what happened. */
    suspend fun run(scenario: Scenario): String {
        Log.i(TAG, "running scenario ${scenario.id}")
        return when (scenario) {
            Scenario.HTTP_SUCCESS -> request { Api.products().let { "Got ${it.size} products" } }
            Scenario.HTTP_NOT_FOUND -> request { Api.product(999).name }
            Scenario.HTTP_SERVER_ERROR -> request { Api.backend("/status/500") }
            Scenario.HTTP_SLOW -> request { Api.backend("/delay/3000") }
            Scenario.HTTP_TIMEOUT -> request { Api.backend("/delay/15000") }
            Scenario.HTTP_UNREACHABLE -> request { Api.get("http://unreachable.invalid/") }
            Scenario.CHECKOUT_SUCCESS -> checkout(productId = 1)
            Scenario.CHECKOUT_FAILURE -> checkout(productId = 4)
            Scenario.SIGN_IN -> {
                Shop.signIn("demo-user")
                "Signed in as demo-user"
            }
            Scenario.LOGS -> {
                Log.d(TAG, "debug log from the logs scenario")
                Log.i(TAG, "info log from the logs scenario")
                Log.w(TAG, "warning log from the logs scenario")
                Log.e(TAG, "error log from the logs scenario")
                // The New Relic plugin sends android.util.Log calls like the
                // ones above as logs. To add attributes of your own, use the
                // agent's log API.
                NewRelic.logAttributes(
                    mapOf("level" to "INFO", "message" to "log with attributes", "scenario" to "logs", "attempt" to 1),
                )
                "Wrote 5 logs"
            }
            Scenario.HANDLED_EXCEPTION -> try {
                "not a number".toInt()
                "No exception"
            } catch (e: NumberFormatException) {
                Log.w(TAG, "could not parse quantity", e)
                NewRelic.recordHandledException(e, mapOf("input" to "not a number"))
                "Caught ${e.javaClass.simpleName}"
            }
            Scenario.CRASH -> {
                // Posted so the crash happens outside the coroutine, like a real
                // bug in a click handler.
                Handler(Looper.getMainLooper()).post {
                    throw IllegalStateException("Sample crash from the crash scenario")
                }
                "Crashing"
            }
            Scenario.ANR -> {
                Handler(Looper.getMainLooper()).post { Thread.sleep(30_000) }
                "Main thread blocked for 30 s"
            }
        }
    }

    private suspend fun request(block: suspend () -> String): String = try {
        block()
    } catch (e: Exception) {
        Log.w(TAG, "request failed: $e")
        "Failed: ${e.message ?: e.javaClass.simpleName}"
    }

    private suspend fun checkout(productId: Int): String = request {
        Shop.cart.clear()
        Shop.addToCart(Api.product(productId))
        val order = Shop.checkout()
        if (order != null) "Order ${order.orderId} placed" else "Checkout failed"
    }
}
