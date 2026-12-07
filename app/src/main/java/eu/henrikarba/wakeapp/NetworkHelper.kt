package eu.henrikarba.wakeapp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class NetworkResult(
    val success: Boolean,
    val error: String? = null,
    val body: String? = null
)

class NetworkHelper {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val streamClient = client.newBuilder()
        .readTimeout(0, TimeUnit.SECONDS)
        .build()

    suspend fun sendWakeRequest(ip: String, port: String, token: String): NetworkResult =
        call(ip, port, token, "/wake", post = true)

    suspend fun palworldAction(ip: String, port: String, token: String, action: String): NetworkResult =
        call(ip, port, token, "/palworld/$action", post = true)

    suspend fun palworldStatus(ip: String, port: String, token: String): NetworkResult =
        call(ip, port, token, "/palworld/status", post = false)

    suspend fun palworldInfo(ip: String, port: String, token: String): NetworkResult =
        call(ip, port, token, "/palworld/info", post = false)

    fun palworldLogsCall(ip: String, port: String, token: String): Call =
        streamClient.newCall(buildRequest(ip, port, token, "/palworld/logs", post = false))

    private fun buildRequest(ip: String, port: String, token: String, path: String, post: Boolean): Request {
        val builder = Request.Builder()
            .url("http://$ip:$port$path")
            .addHeader("Authorization", "Bearer $token")
        if (post) builder.post("".toRequestBody(null))
        return builder.build()
    }

    private suspend fun call(ip: String, port: String, token: String, path: String, post: Boolean): NetworkResult =
        withContext(Dispatchers.IO) {
            try {
                client.newCall(buildRequest(ip, port, token, path, post)).execute().use { response ->
                    val body = response.body?.string()
                    if (response.isSuccessful) {
                        NetworkResult(success = true, body = body)
                    } else {
                        NetworkResult(
                            success = false,
                            error = body?.trim()?.takeIf { it.isNotEmpty() && it.length < 200 }
                                ?: "HTTP ${response.code}: ${response.message}"
                        )
                    }
                }
            } catch (e: Exception) {
                NetworkResult(success = false, error = describe(e))
            }
        }

    companion object {
        fun describe(e: Exception): String = when (e) {
            is java.net.UnknownHostException -> "Cannot reach host - check IP/PORT"
            is java.net.ConnectException -> "Connection refused - is server running?"
            is java.net.SocketTimeoutException -> "Request timeout - server not responding"
            else -> e.message ?: "Unknown error"
        }
    }
}
