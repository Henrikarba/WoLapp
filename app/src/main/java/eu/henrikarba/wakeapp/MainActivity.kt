package eu.henrikarba.wakeapp

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var powerButton: FloatingActionButton
    private lateinit var loadingView: View
    private lateinit var securePrefs: SecurePreferences
    private lateinit var networkHelper: NetworkHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        setupSystemBars()

        securePrefs = SecurePreferences(this)
        networkHelper = NetworkHelper()

        powerButton = findViewById(R.id.powerButton)
        loadingView = findViewById(R.id.loadingView)

        powerButton.setOnClickListener {
            sendWakeRequest()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        try {
            menuInflater.inflate(R.menu.main_menu, menu)
        } catch (e: Exception) {
            // Fallback: add menu item programmatically
            menu?.add(0, R.id.action_settings, 0, "Settings")
        }
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                true
            }
            R.id.action_palworld -> {
                startActivity(Intent(this, PalworldActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun sendWakeRequest() {
        val ip = securePrefs.getIp()
        val port = securePrefs.getPort()
        val token = securePrefs.getToken()

        if (ip.isEmpty() || port.isEmpty() || token.isEmpty()) {
            Toast.makeText(this, "Please configure settings first", Toast.LENGTH_LONG).show()
            startActivity(Intent(this, SettingsActivity::class.java))
            return
        }

        showLoading(true)

        lifecycleScope.launch {
            try {
                val result = networkHelper.sendWakeRequest(ip, port, token)
                showLoading(false)

                if (result.success) {
                    Toast.makeText(this@MainActivity, "✓ Wake request sent successfully!", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(this@MainActivity, "✗ Failed: ${result.error}", Toast.LENGTH_LONG).show()
                }
            } catch (e: Exception) {
                showLoading(false)
                Toast.makeText(this@MainActivity, "✗ Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun showLoading(show: Boolean) {
        powerButton.isEnabled = !show
        loadingView.visibility = if (show) View.VISIBLE else View.GONE
    }
}