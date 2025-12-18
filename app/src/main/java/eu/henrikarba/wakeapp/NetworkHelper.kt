package eu.henrikarba.wakeapp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

data class NetworkResult(
    val success: Boolean,
    val error: String? = null
)

class NetworkHelper {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    suspend fun sendWakeRequest(ip: String, port: String, token: String): NetworkResult = withContext(Dispatchers.IO) {
        try {
            val url = "http://$ip:$port/wake"
            val emptyBody = "".toRequestBody(null)

            val request = Request.Builder()
                .url(url)
                .post(emptyBody)
                .addHeader("Authorization", "Bearer $token")
                .build()

            val response = client.newCall(request).execute()

            if (response.isSuccessful) {
                NetworkResult(success = true)
            } else {
                NetworkResult(
                    success = false,
                    error = "HTTP ${response.code}: ${response.message}"
                )
            }
        } catch (e: java.net.UnknownHostException) {
            NetworkResult(success = false, error = "Cannot reach host - check IP/PORT")
        } catch (e: java.net.ConnectException) {
            NetworkResult(success = false, error = "Connection refused - is server running?")
        } catch (e: java.net.SocketTimeoutException) {
            NetworkResult(success = false, error = "Request timeout - server not responding")
        } catch (e: Exception) {
            NetworkResult(success = false, error = e.message ?: "Unknown error")
        }
    }
}