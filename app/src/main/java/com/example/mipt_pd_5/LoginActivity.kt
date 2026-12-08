package com.example.mipt_pd_5

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.gms.tasks.Task
import com.google.firebase.auth.AuthResult
import com.google.firebase.auth.FirebaseAuth

class LoginActivity : AppCompatActivity() {
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (auth.currentUser != null) return openMap()

        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT)) // light icons on the sky gradient
        setContentView(R.layout.activity_login)
        val pad = (24 * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.ime())
            v.setPadding(bars.left + pad, bars.top + pad, bars.right + pad, bars.bottom + pad)
            insets
        }

        val email = findViewById<EditText>(R.id.email)
        val password = findViewById<EditText>(R.id.password)
        val buttons = listOf(findViewById<Button>(R.id.login), findViewById<Button>(R.id.register))

        fun submit(action: (String, String) -> Task<AuthResult>) {
            val e = email.text.toString().trim()
            val p = password.text.toString()
            if (e.isEmpty() || p.isEmpty()) {
                Toast.makeText(this, "Įveskite el. paštą ir slaptažodį", Toast.LENGTH_SHORT).show()
                return
            }
            buttons.forEach { it.isEnabled = false }
            action(e, p).addOnCompleteListener(this) { task ->
                buttons.forEach { it.isEnabled = true }
                if (task.isSuccessful) openMap()
                else Toast.makeText(this, task.exception?.localizedMessage ?: "Klaida", Toast.LENGTH_LONG).show()
            }
        }

        buttons[0].setOnClickListener { submit(auth::signInWithEmailAndPassword) }
        buttons[1].setOnClickListener { submit(auth::createUserWithEmailAndPassword) }
    }

    private fun openMap() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
