package com.example.studenthousinggaborone

import android.app.DatePickerDialog
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.studenthousinggaborone.databinding.ActivityHomeBinding
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.util.Calendar

class HomeActivity : AppCompatActivity() {

    private val viewModel: HomeViewModel by viewModels()
    private lateinit var binding: ActivityHomeBinding
    private val adapter = ListingAdapter()

    private var selectedDate: String = ""

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) Toast.makeText(this, "Notification permission denied", Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)

        viewModel.initPrefs(this)
        setupRecyclerView()
        setupLocationDropdown()
        setupObservers()
        setupButtons()
        checkNotificationPermission()

        viewModel.fetchListings()
    }

    override fun onResume() {
        super.onResume()
        checkForNewListings()
    }

    private fun setupRecyclerView() {
        binding.rvListings.layoutManager = LinearLayoutManager(this)
        binding.rvListings.adapter = adapter

        adapter.setOnItemClickListener { listingId ->
            startActivity(Intent(this, ListingDetailsActivity::class.java).apply {
                putExtra("LISTING_ID", listingId)
            })
        }
    }

    private fun setupLocationDropdown() {
        val locations = listOf("Broadhurst", "Phakalane", "Extension", "Mogoditshane", "Tlokweng", "Gaborone West", "Old Naledi")
        (binding.spinnerLocation as AutoCompleteTextView).setAdapter(
            ArrayAdapter(this, android.R.layout.simple_list_item_1, locations)
        )
    }

    private fun setupObservers() {
        viewModel.filteredListings.observe(this) { listings ->
            adapter.submitList(listings)
            if (listings.isEmpty()) {
                Toast.makeText(this, "No listings match your filters", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun setupButtons() {

        val calendar = Calendar.getInstance()
        binding.btnPickDate.setOnClickListener {
            DatePickerDialog(
                this,
                { _, year, month, dayOfMonth ->
                    selectedDate = String.format("%02d/%02d/%04d", dayOfMonth, month + 1, year)
                    binding.tvSelectedDate.text = selectedDate
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            ).show()
        }

        binding.btnFilter.setOnClickListener {
            val min = binding.etMinPrice.text.toString().toDoubleOrNull()
            val max = binding.etMaxPrice.text.toString().toDoubleOrNull()
            val loc = (binding.spinnerLocation as AutoCompleteTextView).text.toString().takeIf { it.isNotEmpty() }
            viewModel.applyFilters(min, max, loc, selectedDate.takeIf { it.isNotEmpty() })
        }

        binding.btnSaveAlert.setOnClickListener {
            val min = binding.etMinPrice.text.toString().toDoubleOrNull()
            val max = binding.etMaxPrice.text.toString().toDoubleOrNull()
            val loc = (binding.spinnerLocation as AutoCompleteTextView).text.toString().takeIf { it.isNotEmpty() }
            val date = selectedDate.takeIf { it.isNotEmpty() }

            viewModel.saveAlertPreferences(min, max, loc, date)
            viewModel.updateLastCheckTime()
            Toast.makeText(this, "Alert preferences saved!", Toast.LENGTH_SHORT).show()
        }

        val prefs = getSharedPreferences("AppPrefs", MODE_PRIVATE)
        if (prefs.getString("USER_ROLE", "Student") == "Provider") {
            binding.fabAddListing.visibility = FloatingActionButton.VISIBLE
            binding.fabAddListing.setOnClickListener {
                startActivity(Intent(this, AddListingActivity::class.java))
            }
        }

        binding.btnMyReservations?.setOnClickListener {
            startActivity(Intent(this, MyReservationsActivity::class.java))
        }

        if (getSharedPreferences("AppPrefs", MODE_PRIVATE).getString("USER_ROLE", "Student") == "Provider") {
            val btnMyListings = com.google.android.material.button.MaterialButton(this).apply {
                text = "📋 My Listings & Chats"
                layoutParams = android.view.ViewGroup.LayoutParams(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT
                )
                setOnClickListener {
                    startActivity(Intent(this@HomeActivity, MyListingsActivity::class.java))
                }
            }
            (binding.cardFilters.getChildAt(0) as android.widget.LinearLayout).addView(btnMyListings)
        }
    }

    private fun checkForNewListings() {
        viewModel.checkForNewMatches { count ->
            if (count > 0) {
                sendNotification(count)
            }
        }
    }

    private fun sendNotification(count: Int) {
        val channelId = "alert_channel"
        val manager = getSystemService(NotificationManager::class.java)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Housing Alerts", NotificationManager.IMPORTANCE_HIGH)
            manager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("🏠 New Listings Found!")
            .setContentText("$count new listings match your saved preferences.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        manager.notify(1001, notification)
    }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}