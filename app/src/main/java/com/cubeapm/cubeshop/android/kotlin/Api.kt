package com.cubeapm.cubeshop.android.kotlin

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class Product(val id: Int, val name: String, val price: Double, val description: String)

data class Order(val orderId: String, val amount: Double)

/** Thrown when the backend answers with a non-2xx status. */
class ApiException(val status: Int, message: String) : Exception(message)

/** Thrown when checkout is rejected, e.g. because an item is out of stock. */
class CheckoutException(message: String, cause: Throwable) : Exception(message, cause)

/** Talks to the sample backend (see backend/ and BACKEND_URL in local.properties). */
object Api {
    private val baseUrl = BuildConfig.BACKEND_URL.trimEnd('/')
    private val json = "application/json".toMediaType()

    // A short read timeout so the "timeout" scenario fails quickly.
    private val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    suspend fun products(): List<Product> {
        val array = JSONArray(get("$baseUrl/products"))
        return (0 until array.length()).map { parseProduct(array.getJSONObject(it)) }
    }

    suspend fun product(id: Int): Product = parseProduct(JSONObject(get("$baseUrl/products/$id")))

    suspend fun checkout(cart: Map<Product, Int>): Order {
        val items = JSONArray()
        cart.forEach { (product, quantity) ->
            items.put(JSONObject().put("productId", product.id).put("quantity", quantity))
        }
        val body = JSONObject().put("items", items).toString()
        val response = JSONObject(post("$baseUrl/checkout", body))
        return Order(response.getString("orderId"), response.getDouble("amount"))
    }

    /** GET any path on the backend, e.g. "/status/500". Returns the response body. */
    suspend fun backend(path: String): String = get(baseUrl + path)

    /** GET any URL. Returns the response body. */
    suspend fun get(url: String): String = execute(Request.Builder().url(url).build())

    private suspend fun post(url: String, body: String): String =
        execute(Request.Builder().url(url).post(body.toRequestBody(json)).build())

    private suspend fun execute(request: Request): String = withContext(Dispatchers.IO) {
        client.newCall(request).execute().use { response ->
            val body = response.body.string()
            if (!response.isSuccessful) {
                val message = runCatching { JSONObject(body).getString("error") }.getOrDefault(body)
                throw ApiException(response.code, "HTTP ${response.code}: $message")
            }
            body
        }
    }

    private fun parseProduct(o: JSONObject) = Product(
        id = o.getInt("id"),
        name = o.getString("name"),
        price = o.getDouble("price"),
        description = o.getString("description"),
    )
}
