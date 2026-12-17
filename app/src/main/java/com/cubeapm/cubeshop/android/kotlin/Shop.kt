package com.cubeapm.cubeshop.android.kotlin

import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.newrelic.agent.android.NewRelic

const val TAG = "CubeShop"

/** App-wide state: who is signed in and what is in the cart. */
object Shop {
    var user by mutableStateOf<String?>(null)
        private set

    val cart = mutableStateMapOf<Product, Int>()

    fun signIn(username: String) {
        user = username
        Log.i(TAG, "signed in as $username")
        NewRelic.setUserId(username)
    }

    fun signOut() {
        Log.i(TAG, "signed out")
        NewRelic.setUserId(null)
        user = null
    }

    fun addToCart(product: Product) {
        cart[product] = (cart[product] ?: 0) + 1
        Log.i(TAG, "added ${product.name} to cart")
        NewRelic.recordBreadcrumb("addToCart", mapOf("productId" to product.id, "productName" to product.name))
    }

    fun removeFromCart(product: Product) {
        cart.remove(product)
    }

    val cartTotal: Double
        get() = cart.entries.sumOf { (product, quantity) -> product.price * quantity }

    /**
     * Places an order for everything in the cart. Returns the order, or null if
     * the backend rejected it (the reason is logged).
     */
    suspend fun checkout(): Order? {
        Log.i(TAG, "checkout started: ${cart.size} items, total $cartTotal")
        return try {
            val order = Api.checkout(cart.toMap())
            NewRelic.recordCustomEvent(
                "Purchase",
                mapOf("orderId" to order.orderId, "amount" to order.amount, "items" to cart.values.sum()),
            )
            cart.clear()
            Log.i(TAG, "order ${order.orderId} placed")
            order
        } catch (e: ApiException) {
            val error = CheckoutException("checkout failed: ${e.message}", e)
            Log.e(TAG, error.message, error)
            NewRelic.recordHandledException(error, mapOf("status" to e.status, "cartTotal" to cartTotal))
            null
        }
    }
}
