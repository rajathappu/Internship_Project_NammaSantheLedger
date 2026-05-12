package com.example.nammasantheledger

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)

        val etPhone = findViewById<EditText>(R.id.etLoginPhone)
        val etPin = findViewById<EditText>(R.id.etLoginPin)
        val btnLogin = findViewById<Button>(R.id.btnLogin)

        btnLogin.setOnClickListener {
            val phone = etPhone.text.toString().trim()
            val pin = etPin.text.toString().trim()

            if (phone.isEmpty() || pin.isEmpty()) {
                Toast.makeText(this, "Enter Details", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            FirebaseFirestore.getInstance().collection("users").document(phone).get()
                .addOnSuccessListener { doc ->
                    if (doc.exists() && doc.getString("pin") == pin) {
                        // DOWNLOAD USER DATA
                        val user = User(
                            id = phone,
                            name = doc.getString("name") ?: "Vendor",
                            shopName = doc.getString("shopName") ?: "My Santhe Shop",
                            phone = phone,
                            pin = pin,
                            village = doc.getString("village") ?: "",
                            upiId = doc.getString("upiId") ?: "",
                            photoPath = doc.getString("photoPath") ?: ""
                        )

                        lifecycleScope.launch {
                            // Important: Save to local Room so Dashboard works
                            AppDatabase.getDatabase(this@LoginActivity).ledgerDao().insertUser(user)
                            Prefs(this@LoginActivity).setUserId(phone)

                            startActivity(Intent(this@LoginActivity, MainActivity::class.java))
                            finish()
                        }
                    } else {
                        Toast.makeText(this, "Invalid Details", Toast.LENGTH_SHORT).show()
                    }
                }
        }

        findViewById<TextView>(R.id.btnGoToRegister).setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }
}