package eu.henrikarba.wakeapp

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import org.json.JSONObject

class PalworldActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var statusLoading: ProgressBar
    private lateinit var infoText: TextView
    private lateinit var startButton: Button
    private lateinit var stopButton: Button
    private lateinit var logScroll: ScrollView
    private lateinit var logText: TextView
    private lateinit var securePrefs: SecurePreferences
    private val net = NetworkHelper()

    private var statusJob: Job? = null
    private var logJob: Job? = null
    private var logCall: Call? = null
    private var lastInfoAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_palworld)
        setupSystemBars()

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.palworld)

        securePrefs = SecurePreferences(this)
        statusText = findViewById(R.id.statusText)
        statusLoading = findViewById(R.id.statusLoading)
        infoText = findViewById(R.id.infoText)
        startButton = findViewById(R.id.startButton)
        stopButton = findViewById(R.id.stopButton)
        logScroll = findViewById(R.id.logScroll)
        logText = findViewById(R.id.logText)

        startButton.setOnClickListener { sendAction("start") }
        stopButton.setOnClickListener {
            AlertDialog.Builder(this)
                .setMessage("Stop the Palworld server?")
                .setPositiveButton(R.string.stop) { _, _ -> sendAction("stop") }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        }
        statusText.setOnClickListener { refreshStatus() }
    }

    override fun onStart() {
        super.onStart()
        if (securePrefs.getIp().isEmpty() || securePrefs.getToken().isEmpty()) {
            Toast.makeText(this, "Please configure settings first", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        statusJob = lifecycleScope.launch {
            while (isActive) {
                refreshStatusNow()
                delay(5_000)
            }
        }
        startLogs()
    }

    override fun onStop() {
        super.onStop()
        statusJob?.cancel()
        logCall?.cancel()
        logJob?.cancel()
    }

    private fun refreshStatus() {
        lifecycleScope.launch { refreshStatusNow(forceInfo = true) }
    }

    private suspend fun refreshStatusNow(forceInfo: Boolean = false) {
        statusLoading.visibility = View.VISIBLE
        val r = net.palworldStatus(securePrefs.getIp(), securePrefs.getPort(), securePrefs.getToken())
        statusLoading.visibility = View.INVISIBLE
        val state = if (r.success) r.body?.trim().orEmpty() else null
        showStatus(state, r.error)
        if (state != "active") {
            infoText.visibility = View.GONE
            lastInfoAt = 0L
        } else if (forceInfo || System.currentTimeMillis() - lastInfoAt >= INFO_INTERVAL_MS) {
            lastInfoAt = System.currentTimeMillis()
            refreshInfo()
        }
    }

    private suspend fun refreshInfo() {
        val r = net.palworldInfo(securePrefs.getIp(), securePrefs.getPort(), securePrefs.getToken())
        infoText.visibility = View.VISIBLE
        infoText.text = try {
            if (!r.success) throw IllegalStateException(r.error)
            val json = JSONObject(r.body ?: "")
            val m = json.getJSONObject("metrics")
            val players = json.getJSONArray("players")
            val names = (0 until players.length()).map { players.getJSONObject(it).optString("name") }
            val uptime = m.optLong("uptime")
            buildString {
                append("${m.optInt("currentplayernum")}/${m.optInt("maxplayernum")} players")
                append(" · ${m.optInt("serverfps")} fps")
                append(" · up ${uptime / 3600}h ${uptime % 3600 / 60}m")
                append(" · day ${m.optInt("days")}")
                if (names.isNotEmpty()) append("\n" + names.joinToString(", "))
                if (!json.isNull("idle_shutdown_in")) {
                    val s = json.getInt("idle_shutdown_in")
                    append("\nEmpty, stopping in ${s / 60}:${"%02d".format(s % 60)}")
                }
            }
        } catch (e: Exception) {
            "REST API: ${e.message}"
        }
    }

    private fun showStatus(state: String?, error: String?) {
        val (label, color) = when (state) {
            "active" -> "Running" to R.color.ok
            "activating" -> "Starting… (updating)" to R.color.warn
            "deactivating" -> "Stopping…" to R.color.warn
            "inactive" -> "Stopped" to R.color.text_secondary
            "failed" -> "Failed" to R.color.danger
            null -> "Unreachable: $error" to R.color.danger
            else -> state to R.color.text_secondary
        }
        statusText.text = label
        statusText.setTextColor(ContextCompat.getColor(this, color))
        startButton.isEnabled = state == "inactive" || state == "failed"
        stopButton.isEnabled = state == "active" || state == "activating"
    }

    private fun sendAction(action: String) {
        startButton.isEnabled = false
        stopButton.isEnabled = false
        lifecycleScope.launch {
            val r = net.palworldAction(securePrefs.getIp(), securePrefs.getPort(), securePrefs.getToken(), action)
            if (!r.success) {
                Toast.makeText(this@PalworldActivity, "✗ $action failed: ${r.error}", Toast.LENGTH_LONG).show()
            }
            refreshStatusNow()
        }
    }

    private fun startLogs() {
        logText.text = ""
        val call = net.palworldLogsCall(securePrefs.getIp(), securePrefs.getPort(), securePrefs.getToken())
        logCall = call
        logJob = lifecycleScope.launch {
            val error = withContext(Dispatchers.IO) {
                try {
                    call.execute().use { response ->
                        if (!response.isSuccessful) return@withContext "HTTP ${response.code}"
                        val source = response.body!!.source()
                        while (true) {
                            val line = source.readUtf8Line() ?: break
                            withContext(Dispatchers.Main) { appendLog(line) }
                        }
                        "stream closed"
                    }
                } catch (e: Exception) {
                    if (call.isCanceled()) null else NetworkHelper.describe(e)
                }
            }
            if (error != null) appendLog("[log: $error]")
        }
    }

    private fun appendLog(line: String) {
        val atBottom = !logScroll.canScrollVertically(1)
        logText.append(line)
        logText.append("\n")
        if (logText.length() > MAX_LOG_CHARS) {
            val text = logText.text
            val cut = text.indexOf('\n', text.length - MAX_LOG_CHARS / 2)
            logText.text = text.subSequence(cut + 1, text.length)
        }
        if (atBottom) logScroll.post { logScroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    companion object {
        private const val MAX_LOG_CHARS = 100_000
        private const val INFO_INTERVAL_MS = 60_000L
    }
}
