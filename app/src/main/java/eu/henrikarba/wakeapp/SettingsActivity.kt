package eu.henrikarba.wakeapp

import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    private lateinit var ipInput: EditText
    private lateinit var portInput: EditText
    private lateinit var tokenInput: EditText
    private lateinit var saveButton: Button
    private lateinit var securePrefs: SecurePreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        setupSystemBars()

        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Settings"

        securePrefs = SecurePreferences(this)

        ipInput = findViewById(R.id.ipInput)
        portInput = findViewById(R.id.portInput)
        tokenInput = findViewById(R.id.tokenInput)
        saveButton = findViewById(R.id.saveButton)

        // Load existing values
        ipInput.setText(securePrefs.getIp())
        portInput.setText(securePrefs.getPort())
        tokenInput.setText(securePrefs.getToken())

        saveButton.setOnClickListener {
            saveSettings()
        }
    }

    private fun saveSettings() {
        val ip = ipInput.text.toString().trim()
        val port = portInput.text.toString().trim()
        val token = tokenInput.text.toString().trim()

        if (ip.isEmpty() || port.isEmpty() || token.isEmpty()) {
            Toast.makeText(this, "All fields are required", Toast.LENGTH_SHORT).show()
            return
        }

        securePrefs.saveIp(ip)
        securePrefs.savePort(port)
        securePrefs.saveToken(token)

        Toast.makeText(this, "Settings saved!", Toast.LENGTH_SHORT).show()
        finish()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}