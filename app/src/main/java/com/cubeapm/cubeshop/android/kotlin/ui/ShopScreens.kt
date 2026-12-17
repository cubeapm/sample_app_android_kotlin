package com.cubeapm.cubeshop.android.kotlin.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.cubeapm.cubeshop.android.kotlin.Api
import com.cubeapm.cubeshop.android.kotlin.Product
import com.cubeapm.cubeshop.android.kotlin.Shop
import kotlinx.coroutines.launch
import java.util.Locale

private fun price(value: Double) = String.format(Locale.US, "$%.2f", value)

/** Loads something once and shows a spinner, the content, or the error. */
@Composable
private fun <T> Loading(key: Any, load: suspend () -> T, content: @Composable (T) -> Unit) {
    var result by remember(key) { mutableStateOf<Result<T>?>(null) }
    LaunchedEffect(key) { result = runCatching { load() } }
    val current = result
    when {
        current == null -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        current.isSuccess -> content(current.getOrThrow())
        else -> Text(
            "Could not load: ${current.exceptionOrNull()?.message}\nIs the backend running?",
            Modifier.padding(16.dp),
        )
    }
}

@Composable
fun ProductsScreen(onOpen: (Product) -> Unit) {
    Loading(key = Unit, load = { Api.products() }) { products ->
        LazyColumn(Modifier.testTag("products")) {
            items(products, key = { it.id }) { product ->
                ListItem(
                    modifier = Modifier.clickable { onOpen(product) }.testTag("product-${product.id}"),
                    headlineContent = { Text(product.name) },
                    supportingContent = { Text(product.description) },
                    trailingContent = { Text(price(product.price)) },
                )
                HorizontalDivider()
            }
        }
    }
}

@Composable
fun ProductScreen(id: Int) {
    Loading(key = id, load = { Api.product(id) }) { product ->
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(product.name, style = MaterialTheme.typography.headlineSmall)
            Text(product.description)
            Text(price(product.price), style = MaterialTheme.typography.titleMedium)
            Button(onClick = { Shop.addToCart(product) }, Modifier.testTag("add-to-cart")) {
                Text("Add to cart")
            }
        }
    }
}

@Composable
fun CartScreen() {
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (Shop.cart.isEmpty()) {
            Text("Your cart is empty.")
        }
        Shop.cart.forEach { (product, quantity) ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("$quantity × ${product.name}", Modifier.weight(1f))
                Text(price(product.price * quantity))
                TextButton(onClick = { Shop.removeFromCart(product) }) { Text("Remove") }
            }
        }
        if (Shop.cart.isNotEmpty()) {
            Text("Total ${price(Shop.cartTotal)}", style = MaterialTheme.typography.titleMedium)
            Button(
                enabled = !busy,
                modifier = Modifier.testTag("checkout"),
                onClick = {
                    busy = true
                    scope.launch {
                        val order = Shop.checkout()
                        status = if (order != null) "Order ${order.orderId} placed." else "Checkout failed. Try again later."
                        busy = false
                    }
                },
            ) { Text("Check out") }
        }
        status?.let { Text(it, Modifier.testTag("checkout-status")) }
    }
}

@Composable
fun AccountScreen() {
    var username by remember { mutableStateOf("") }
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val user = Shop.user
        if (user != null) {
            Text("Signed in as $user")
            OutlinedButton(onClick = { Shop.signOut() }, Modifier.testTag("sign-out")) { Text("Sign out") }
        } else {
            OutlinedTextField(
                value = username,
                onValueChange = { username = it.trim() },
                label = { Text("Username") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth().testTag("username"),
            )
            Button(
                enabled = username.isNotEmpty(),
                onClick = { Shop.signIn(username) },
                modifier = Modifier.testTag("sign-in"),
            ) { Text("Sign in") }
        }
        Spacer(Modifier.padding(4.dp))
    }
}
