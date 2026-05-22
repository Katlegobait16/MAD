package com.example.studenthousinggaborone

import android.app.DatePickerDialog
import android.net.Uri
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.example.studenthousinggaborone.databinding.ActivityAddListingBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import java.util.Calendar
import java.util.UUID

class AddListingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddListingBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var db: FirebaseFirestore
    private lateinit var storage: FirebaseStorage
    private var selectedImageUri: Uri? = null
    private var selectedDate: String = ""

    private val getContent = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        selectedImageUri = uri
        uri?.let {
            Glide.with(this).load(it).into(binding.ivListingImage)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddListingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        db = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()

        setupLocationSpinner()
        setupDatePicker()
        setupListeners()
    }

    private fun setupLocationSpinner() {
        val locations = listOf("Broadhurst", "Phakalane", "Extension", "Mogoditshane", "Tlokweng", "Gaborone West", "Old Naledi")
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, locations)
        (binding.spinnerLocation as AutoCompleteTextView).setAdapter(adapter)
    }

    private fun setupDatePicker() {
        val calendar = Calendar.getInstance()
        binding.btnPickDate.setOnClickListener {
            DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    selectedDate = "$dayOfMonth/${month + 1}/$year"
                    binding.tvSelectedDate.text = selectedDate
                    binding.tvSelectedDate.setTextColor(getColor(android.R.color.black))
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }
    }

    private fun setupListeners() {
        binding.btnPickImage.setOnClickListener {
            getContent.launch("image/*")
        }

        binding.fabSubmit.setOnClickListener {
            submitListing()
        }
    }

    private fun submitListing() {
        val title = binding.etTitle.text.toString().trim()
        val price = binding.etPrice.text.toString().trim()
        val location = (binding.spinnerLocation as? AutoCompleteTextView)?.text.toString()
        val type = binding.etType.text.toString().trim()
        val amenities = binding.etAmenities.text.toString().trim()
        val deposit = binding.etDeposit.text.toString().trim()

        if (title.isEmpty() || price.isEmpty() || selectedDate.isEmpty() || deposit.isEmpty()) {
            Toast.makeText(this, "Please fill all required fields and select a date.", Toast.LENGTH_SHORT).show()
            return
        }
        if (selectedImageUri == null) {
            Toast.makeText(this, "Please select an image.", Toast.LENGTH_SHORT).show()
            return
        }

        binding.fabSubmit.isEnabled = false
        Toast.makeText(this, "Uploading image...", Toast.LENGTH_SHORT).show()

        val imageRef = storage.reference.child("listing_images/${UUID.randomUUID()}.jpg")

        imageRef.putFile(selectedImageUri!!)
            .addOnSuccessListener {
                imageRef.downloadUrl.addOnSuccessListener { imageUrl ->
                    saveListingToFirestore(
                        title, price.toDoubleOrNull() ?: 0.0, location, type,
                        amenities, selectedDate, deposit.toDoubleOrNull() ?: 0.0,
                        imageUrl.toString()
                    )
                }.addOnFailureListener { e ->
                    binding.fabSubmit.isEnabled = true
                    Toast.makeText(this, "Failed to get image URL: ${e.message}", Toast.LENGTH_LONG).show()
                }
            }
            .addOnFailureListener { e ->
                binding.fabSubmit.isEnabled = true
                Toast.makeText(this, "Image upload failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun saveListingToFirestore(
        title: String, price: Double, location: String, type: String,
        amenities: String, date: String, deposit: Double, imageUrl: String
    ) {
        val userEmail = auth.currentUser?.email ?: "Unknown"
        val listingId = UUID.randomUUID().toString()

        val newListing = Listing(
            id = listingId,
            title = title,
            price = price,
            location = location,
            type = type,
            amenities = amenities,
            availabilityDate = date,
            depositAmount = deposit,
            imageUrl = imageUrl,
            status = "Available",
            providerEmail = userEmail,
            latitude = -24.6537 + (Math.random() - 0.5) * 0.1,
            longitude = 25.9262 + (Math.random() - 0.5) * 0.1,
            reservedBy = "",
            createdAt = System.currentTimeMillis()
        )

        db.collection("listings").document(listingId).set(newListing)
            .addOnSuccessListener {
                Toast.makeText(this, "✅ Listing created!", Toast.LENGTH_SHORT).show()
                finish()
            }
            .addOnFailureListener { e ->
                binding.fabSubmit.isEnabled = true
                Toast.makeText(this, "❌ Failed to save: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }
}