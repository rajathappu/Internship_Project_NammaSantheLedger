package com.example.nammasantheledger

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.animation.AnimationUtils
import android.widget.ImageView
import androidx.appcompat.app.AppCompatActivity

class SplashActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        // Make status bar icons dark so they show on white background
        window.decorView.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR

        val logo = findViewById<ImageView>(R.id.ivSplashLogo)
        val animation = AnimationUtils.loadAnimation(this, R.anim.splash_anim)
        logo.startAnimation(animation)

        Handler(Looper.getMainLooper()).postDelayed({
            val userId = Prefs(this).getUserId()
            val intent = if (userId.isEmpty()) {
                Intent(this, LoginActivity::class.java)
            } else {
                Intent(this, MainActivity::class.java)
            }
            startActivity(intent)
            finish()
        }, 2500)
    }
}