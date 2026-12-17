package com.cubeapm.cubeshop.android.kotlin

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import com.cubeapm.cubeshop.android.kotlin.ui.CubeShopApp

class MainActivity : ComponentActivity() {
    /** Scenario requested by a cubeshop-android-kotlin://scenario/<id> deep link, if any. */
    private val pendingScenario = mutableStateOf<Scenario?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleDeepLink(intent)
        setContent {
            CubeShopApp(
                pendingScenario = pendingScenario.value,
                onScenarioHandled = { pendingScenario.value = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent?) {
        val uri = intent?.data ?: return
        if (uri.scheme == "cubeshop-android-kotlin" && uri.host == "scenario") {
            pendingScenario.value = Scenario.fromId(uri.lastPathSegment)
        }
    }
}
