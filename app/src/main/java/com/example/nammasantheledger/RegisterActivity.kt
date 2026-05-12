package com.example.nammasantheledger

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class RegisterActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        val dbCloud = FirebaseFirestore.getInstance()
        val dbLocal = AppDatabase.getDatabase(this).ledgerDao()
        val prefs = Prefs(this)

        val btnReg = findViewById<Button>(R.id.btnRegister)

        btnReg.setOnClickListener {
            val name = findViewById<EditText>(R.id.etRegName).text.toString().trim()
            val shop = findViewById<EditText>(R.id.etRegShop).text.toString().trim()
            val phone = findViewById<EditText>(R.id.etRegPhone).text.toString().trim()
            val village = findViewById<EditText>(R.id.etRegVillage).text.toString().trim()
            val pin = findViewById<EditText>(R.id.etRegPin).text.toString().trim()

            // 1. Validation
            if (name.isEmpty() || shop.isEmpty() || phone.length < 10 || pin.length < 4) {
                Toast.makeText(this, "Please fill all details correctly", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            // 2. Disable button to prevent double clicks
            btnReg.isEnabled = false
            btnReg.text = "Registering..."

            val newUser = User(
                id = phone, // Use phone as the primary key
                name = name,
                shopName = shop,
                phone = phone,
                pin = pin,
                village = village
            )

            // 3. Save to Cloud (Firebase)
            dbCloud.collection("users").document(phone).set(newUser)
                .addOnSuccessListener {
                    // 4. Save to Local (Room)
                    lifecycleScope.launch {
                        try {
                            dbLocal.insertUser(newUser)
                            prefs.setUserId(phone)

                            Toast.makeText(this@RegisterActivity, "Registered Successfully!", Toast.LENGTH_SHORT).show()

                            // Move to Dashboard
                            val intent = Intent(this@RegisterActivity, MainActivity::class.java)
                            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                            startActivity(intent)
                            finish()
                        } catch (e: Exception) {
                            btnReg.isEnabled = true
                            btnReg.text = "CREATE ACCOUNT"
                            Toast.makeText(this@RegisterActivity, "Local Save Error: ${e.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                }
                .addOnFailureListener { e ->
                    btnReg.isEnabled = true
                    btnReg.text = "CREATE ACCOUNT"
                    Toast.makeText(this@RegisterActivity, "Cloud Error: ${e.message}. Check Internet.", Toast.LENGTH_LONG).show()
                }
        }
    }
}