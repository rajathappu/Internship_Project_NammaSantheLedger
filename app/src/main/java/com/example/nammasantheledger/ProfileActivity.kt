package com.example.nammasantheledger

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.*
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.launch

class ProfileActivity : AppCompatActivity() {
    private lateinit var dbLocal: LedgerDao
    private val dbCloud = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()
    private lateinit var prefs: Prefs
    private var userId: String = ""
    private var cloudPhotoUrl: String? = null // Store the web link here

    private lateinit var imgProfile: ImageView
    private lateinit var progressBar: ProgressBar

    // 1. Pick Image and Upload to Firebase Storage immediately
    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let {
            uploadImageToFirebase(it)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_profile)

        prefs = Prefs(this)
        userId = prefs.getUserId()
        dbLocal = AppDatabase.getDatabase(this).ledgerDao()

        imgProfile = findViewById(R.id.imgProfile)
        progressBar = ProgressBar(this) // To show upload progress (Optional UI)

        val etName = findViewById<EditText>(R.id.etProfName)
        val etShop = findViewById<EditText>(R.id.etProfShop)
        val etVillage = findViewById<EditText>(R.id.etProfVillage)
        val etUpi = findViewById<EditText>(R.id.etProfUpi)

        // 2. Load Data from Local Room
        dbLocal.getUserById(userId).observe(this) { user ->
            user?.let {
                etName.setText(it.name)
                etShop.setText(it.shopName)
                etVillage.setText(it.village)
                etUpi.setText(it.upiId ?: "")
                cloudPhotoUrl = it.photoPath // This now stores the URL

                if (!it.photoPath.isNullOrEmpty()) {
                    Glide.with(this).load(it.photoPath).circleCrop().into(imgProfile)
                }
            }
        }

        findViewById<Button>(R.id.btnChangePhoto).setOnClickListener { pickImageLauncher.launch("image/*") }

        // 3. Save All Details
        findViewById<Button>(R.id.btnUpdateProfile).setOnClickListener {
            lifecycleScope.launch {
                val userObj = dbLocal.getUserByIdSynchronous(userId)
                userObj?.let {
                    val updatedUser = it.copy(
                        name = etName.text.toString(),
                        shopName = etShop.text.toString(),
                        village = etVillage.text.toString(),
                        upiId = etUpi.text.toString(),
                        photoPath = cloudPhotoUrl // Saving the web URL
                    )

                    dbLocal.updateUser(updatedUser)
                    dbCloud.collection("users").document(userId).set(updatedUser)

                    Toast.makeText(this@ProfileActivity, "Profile Synced to Cloud!", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
        }

        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            prefs.logout()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun uploadImageToFirebase(fileUri: Uri) {
        if (userId.isEmpty()) {
            Toast.makeText(this, "Please log in again", Toast.LENGTH_SHORT).show()
            return
        }
        // 1. Create a safe filename (remove any symbols from phone number)
        val safeUserId = userId.filter { it.isLetterOrDigit() }
        val ref = storage.reference.child("profile_pics/$safeUserId.jpg")

        Toast.makeText(this, "Uploading...", Toast.LENGTH_SHORT).show()

        // 2. Start the upload
        val uploadTask = ref.putFile(fileUri)

        uploadTask.addOnSuccessListener {
            // 3. ONLY after success, ask for the URL
            ref.downloadUrl.addOnSuccessListener { uri ->
                cloudPhotoUrl = uri.toString()

                // 4. Update UI immediately
                Glide.with(this)
                    .load(cloudPhotoUrl)
                    .circleCrop()
                    .into(imgProfile)

                Toast.makeText(this, "Photo Uploaded!", Toast.LENGTH_SHORT).show()
            }.addOnFailureListener { e ->
                Toast.makeText(this, "Error getting URL: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }.addOnFailureListener { e ->
            // If it fails here, check your internet or Firebase Rules
            Toast.makeText(this, "Upload Failed: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }
}