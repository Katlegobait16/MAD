package com.example.studenthousinggaborone

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.studenthousinggaborone.databinding.ActivityMyReservationsBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MyReservationsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMyReservationsBinding
    private lateinit var db: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private val adapter = ListingAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMyReservationsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        binding.rvReservations.layoutManager = LinearLayoutManager(this)
        binding.rvReservations.adapter = adapter

        adapter.setOnItemClickListener { listingId ->
            startActivity(Intent(this, ListingDetailsActivity::class.java).apply {
                putExtra("LISTING_ID", listingId)
            })
        }

        loadMyReservations()
    }

    private fun loadMyReservations() {
        val userEmail = auth.currentUser?.email ?: run {
            Toast.makeText(this, "❌ Please login first", Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        db.collection("listings")
            .whereEqualTo("status", "Reserved")
            .whereEqualTo("reservedBy", userEmail)
            .get()
            .addOnSuccessListener { result ->
                val reservations = result.map { doc ->
                    doc.toObject(Listing::class.java).apply { id = doc.id }
                }

                if (reservations.isEmpty()) {
                    binding.tvEmpty.visibility = android.view.View.VISIBLE
                    binding.rvReservations.visibility = android.view.View.GONE
                } else {
                    binding.tvEmpty.visibility = android.view.View.GONE
                    binding.rvReservations.visibility = android.view.View.VISIBLE
                    adapter.submitList(reservations)
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to load reservations: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }
}