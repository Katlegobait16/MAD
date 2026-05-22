package com.example.studenthousinggaborone

import android.os.Bundle
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlin.random.Random

class SeederActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var tvStatus: TextView
    private lateinit var progressBar: ProgressBar
    private lateinit var btnSeed: Button

    private val locations = listOf(
        "Broadhurst", "Phakalane", "Extension", "Mogoditshane",
        "Tlokweng", "Gaborone West", "Old Naledi", "Block 8"
    )

    private val amenitiesList = listOf(
        "WiFi Included", "Water Included", "Prepaid Electricity",
        "Security 24/7", "Fenced Yard", "Near Campus", "Furnished", "Pet Friendly"
    )

    private val titleTemplates = listOf(
        "Spacious Room Near UB", "Affordable Student Apartment", "Modern Shared House",
        "Quiet Studio in Broadhurst", "Furnished Room with WiFi", "Safe & Secure Listing",
        "Budget-Friendly Accommodation", "Newly Renovated Room", "Close to Campus & Shops",
        "Private Room with Ensuite", "Cozy Flat in Phakalane", "Student Housing with Utilities"
    )

    private val unsplashImages = listOf(
        "https://images.unsplash.com/photo-1522708323590-d24dbb6b0267",
        "https://images.unsplash.com/photo-1502672260266-1c1ef2d93688",
        "https://images.unsplash.com/photo-1560448204-e02f11c3d0e2",
        "https://images.unsplash.com/photo-1493809842364-78817add7ffb",
        "https://images.unsplash.com/photo-1505691938895-1758d7feb511",
        "https://images.unsplash.com/photo-1512917774080-9991f1c4c750",
        "https://images.unsplash.com/photo-1484154218962-a1c002085d2f",
        "https://images.unsplash.com/photo-1502005229762-cf1b2da7c5d6",
        "https://images.unsplash.com/photo-1560185127-6ed189bf02f4",
        "https://images.unsplash.com/photo-1522708323590-d24dbb6b0267"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_seeder)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()

        tvStatus = findViewById(R.id.tv_status)
        progressBar = findViewById(R.id.progress_bar)
        btnSeed = findViewById(R.id.btn_seed)

        btnSeed.setOnClickListener {
            startSeeding()
        }
    }

    private fun startSeeding() {
        btnSeed.isEnabled = false
        progressBar.visibility = android.view.View.VISIBLE
        tvStatus.text = "🔄 Creating 50 users and 50 listings..."

        seedUsersAndListings()
    }

    private fun seedUsersAndListings() {
        val random = Random
        var usersCreated = 0
        var listingsCreated = 0
        val totalUsers = 50
        val totalListings = 50

        for (i in 1..totalUsers) {
            val email = "student$i@test.com"
            val password = "password123"
            val role = if (i <= 10) "Provider" else "Student"

            auth.createUserWithEmailAndPassword(email, password)
                .addOnSuccessListener { result ->
                    val uid = result.user?.uid ?: return@addOnSuccessListener
                    val userMap = hashMapOf(
                        "email" to email,
                        "role" to role,
                        "uid" to uid,
                        "name" to "Test User $i",
                        "createdAt" to System.currentTimeMillis()
                    )

                    db.collection("users").document(uid).set(userMap)
                        .addOnSuccessListener {
                            usersCreated++
                            tvStatus.text = "Created users: $usersCreated/$totalUsers"

                            // After all users created, start listings
                            if (usersCreated == totalUsers) {
                                seedListingsOnly(random, totalListings)
                            }
                        }
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("Seeder", "User $i failed: ${e.message}")
                    // Continue anyway
                    usersCreated++
                    if (usersCreated == totalUsers) {
                        seedListingsOnly(random, totalListings)
                    }
                }

            Thread.sleep(200)
        }
    }

    private fun seedListingsOnly(random: Random, totalListings: Int) {
        var listingsCreated = 0

        for (i in 1..totalListings) {
            val providerIndex = random.nextInt(1, 11) // Pick from first 10 providers
            val providerEmail = "student$providerIndex@test.com"
            val randomTitle = "${titleTemplates.random()} - ${random.nextInt(100, 999)}"
            val randomImage = unsplashImages.random()

            val listingData = hashMapOf(
                "title" to randomTitle,
                "price" to random.nextInt(1500, 3500).toDouble(),
                "location" to locations.random(),
                "type" to if (random.nextBoolean()) "Single Room" else "Shared Apartment",
                "amenities" to amenitiesList.shuffled().take(3).joinToString(", "),
                "availabilityDate" to "01/${random.nextInt(1, 13)}/2026",
                "depositAmount" to random.nextInt(500, 2000).toDouble(),
                "imageUrl" to randomImage,
                "status" to "Available",
                "providerEmail" to providerEmail,
                "latitude" to -24.6537 + random.nextDouble(-0.05, 0.05),
                "longitude" to 25.9262 + random.nextDouble(-0.05, 0.05),
                "createdAt" to System.currentTimeMillis(),
                "reservedBy" to ""
            )

            db.collection("listings").add(listingData)
                .addOnSuccessListener {
                    listingsCreated++
                    tvStatus.text = "Created listings: $listingsCreated/$totalListings"

                    if (listingsCreated == totalListings) {
                        onSeedingComplete()
                    }
                }
                .addOnFailureListener { e ->
                    android.util.Log.e("Seeder", "Listing $i failed: ${e.message}")
                    if (listingsCreated == totalListings - 1) {
                        onSeedingComplete()
                    }
                }

            Thread.sleep(100)
        }
    }

    private fun onSeedingComplete() {
        Toast.makeText(this, "✅ 50 users + 50 listings created!", Toast.LENGTH_LONG).show()
        tvStatus.text = "✅ Database Ready!"
        btnSeed.isEnabled = true
        progressBar.visibility = android.view.View.GONE
    }
}