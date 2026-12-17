package com.cubeapm.cubeshop.android.kotlin.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import com.cubeapm.cubeshop.android.kotlin.Scenario
import com.cubeapm.cubeshop.android.kotlin.ScenarioRunner
import kotlinx.coroutines.launch

@Composable
fun ScenariosScreen() {
    val scope = rememberCoroutineScope()
    val results = remember { mutableStateMapOf<Scenario, String>() }

    LazyColumn(Modifier.testTag("scenarios")) {
        items(Scenario.entries) { scenario ->
            ListItem(
                modifier = Modifier
                    .testTag("scenario-${scenario.id}")
                    .clickable {
                        results[scenario] = "Running…"
                        scope.launch { results[scenario] = ScenarioRunner.run(scenario) }
                    },
                headlineContent = { Text(scenario.title) },
                supportingContent = { Text(results[scenario] ?: scenario.description) },
            )
            HorizontalDivider()
        }
    }
}
