package com.example.studenthousinggaborone

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.studenthousinggaborone.databinding.ActivityListingDetailsBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ListingDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityListingDetailsBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private var listingId: String = ""
    private var currentListing: Listing? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityListingDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        listingId = intent.getStringExtra("LISTING_ID") ?: ""
        if (listingId.isEmpty()) {
            Toast.makeText(this, "❌ Error: No listing selected", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        loadListingDetails()

        binding.btnChat.setOnClickListener {
            val intent = Intent(this, ChatActivity::class.java)
            intent.putExtra("LISTING_ID", listingId)
            startActivity(intent)
        }

        binding.btnReserve.setOnClickListener {
            if (currentListing?.status == "Available") {
                startReservationFlow()
            } else {
                Toast.makeText(this, "⚠️ This room is already reserved", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadListingDetails() {
        db.collection("listings").document(listingId).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    currentListing = document.toObject(Listing::class.java)

                    Log.d("ListingDebug", "Loaded: ${currentListing?.title}")
                    Log.d("ListingDebug", "Image URL: ${currentListing?.imageUrl}")

                    currentListing?.let { listing ->
                        binding.tvTitle.text = listing.title
                        binding.chipPrice.text = String.format("%.2f BWP", listing.price)
                        binding.tvLocation.text = "📍 ${listing.location}, Gaborone"
                        binding.tvTypeAvailability.text = "${listing.type} • Available: ${listing.availabilityDate}"
                        binding.tvAmenities.text = listing.amenities
                        binding.tvDeposit.text = String.format("%.2f BWP", listing.depositAmount)
                        binding.chipStatus.text = listing.status

                        if (listing.imageUrl.isNotEmpty()) {
                            Log.d("ListingDebug", "Loading image with Glide")
                            Glide.with(this)
                                .load(listing.imageUrl)
                                .placeholder(android.R.drawable.ic_menu_gallery)
                                .error(android.R.drawable.ic_menu_gallery)
                                .into(binding.ivListingImage)
                        } else {
                            Log.e("ListingDebug", "Image URL is empty!")
                        }

                        if (listing.status == "Reserved") {
                            binding.btnReserve.isEnabled = false
                            binding.btnReserve.text = "Already Reserved"
                        }
                    }
                } else {
                    Toast.makeText(this, "❌ Listing not found", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            .addOnFailureListener { e ->
                Log.e("ListingDebug", "Failed: ${e.message}")
                Toast.makeText(this, "❌ Error: ${e.message}", Toast.LENGTH_LONG).show()
                finish()
            }
    }

    private fun startReservationFlow() {
        val intent = Intent(this, PaymentActivity::class.java).apply {
            putExtra("LISTING_ID", listingId)
            putExtra("LISTING_TITLE", binding.tvTitle.text.toString())
            putExtra("DEPOSIT_AMOUNT", binding.tvDeposit.text.toString())
        }
        startActivity(intent)
    }
}