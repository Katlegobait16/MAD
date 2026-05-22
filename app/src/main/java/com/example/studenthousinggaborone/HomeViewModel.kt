package com.example.studenthousinggaborone

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HomeViewModel : ViewModel() {

    private val db = FirebaseFirestore.getInstance()
    private val _allListings = MutableLiveData<List<Listing>>()
    private val _filteredListings = MutableLiveData<List<Listing>>()
    val filteredListings: LiveData<List<Listing>> = _filteredListings

    private lateinit var prefs: SharedPreferences
    private val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())

    fun initPrefs(context: Context) {
        prefs = context.getSharedPreferences("AlertPrefs", Context.MODE_PRIVATE)
    }

    fun fetchListings() {
        viewModelScope.launch {
            Log.d("HomeDebug", "Fetching listings from Firestore...")
            db.collection("listings")
                .whereEqualTo("status", "Available")
                .get()
                .addOnSuccessListener { result ->
                    Log.d("HomeDebug", "Found ${result.size()} listings")
                    val fetched = result.map { doc ->
                        doc.toObject(Listing::class.java).apply { id = doc.id }
                    }
                    _allListings.value = fetched
                    applyFilters() // Re-apply saved filters
                }
                .addOnFailureListener { e ->
                    Log.e("HomeDebug", "Fetch failed: ${e.message}")
                    _filteredListings.value = emptyList()
                }
        }
    }

    fun applyFilters(minPrice: Double? = null, maxPrice: Double? = null, location: String? = null, minDate: String? = null) {
        val all = _allListings.value ?: return
        val filtered = all.filter { listing ->
            val priceMatch = (minPrice == null || listing.price >= minPrice) &&
                    (maxPrice == null || listing.price <= maxPrice)
            val locationMatch = location.isNullOrEmpty() || listing.location.equals(location, ignoreCase = true)

            var dateMatch = true
            if (!minDate.isNullOrEmpty()) {
                try {
                    val availDate = sdf.parse(listing.availabilityDate)
                    val filterDate = sdf.parse(minDate)
                    if (availDate != null && filterDate != null) {
                        dateMatch = !availDate.before(filterDate)
                    }
                } catch (e: Exception) {
                    Log.e("HomeDebug", "Date parse error: ${e.message}")
                }
            }

            priceMatch && locationMatch && dateMatch
        }
        _filteredListings.value = filtered
    }

    fun saveAlertPreferences(minPrice: Double?, maxPrice: Double?, location: String?, minDate: String?) {
        prefs.edit()
            .putString("minPrice", minPrice?.toString())
            .putString("maxPrice", maxPrice?.toString())
            .putString("location", location)
            .putString("minDate", minDate)
            .apply()
    }

    fun getSavedPreferences(): FilterPreferences {
        return FilterPreferences(
            minPrice = prefs.getString("minPrice", null)?.toDoubleOrNull(),
            maxPrice = prefs.getString("maxPrice", null)?.toDoubleOrNull(),
            location = prefs.getString("location", null),
            minDate = prefs.getString("minDate", null)
        )
    }

    fun checkForNewMatches(callback: (Int) -> Unit) {
        val prefs = getSavedPreferences()
        val lastCheck = prefs.lastCheckTime ?: 0L

        db.collection("listings")
            .whereEqualTo("status", "Available")
            .whereGreaterThan("createdAt", lastCheck)
            .get()
            .addOnSuccessListener { result ->
                val newMatches = result.filter { doc ->
                    val listing = doc.toObject(Listing::class.java).apply { id = doc.id }
                    matchesPreferences(listing, prefs)
                }
                callback(newMatches.size)
            }
            .addOnFailureListener { callback(0) }
    }

    fun updateLastCheckTime() {
        prefs.edit().putLong("lastCheckTime", System.currentTimeMillis()).apply()
    }

    private fun matchesPreferences(listing: Listing, prefs: FilterPreferences): Boolean {
        val priceMatch = (prefs.minPrice == null || listing.price >= prefs.minPrice) &&
                (prefs.maxPrice == null || listing.price <= prefs.maxPrice)
        val locationMatch = prefs.location.isNullOrEmpty() || listing.location.equals(prefs.location, ignoreCase = true)

        var dateMatch = true
        if (!prefs.minDate.isNullOrEmpty()) {
            try {
                val availDate = sdf.parse(listing.availabilityDate)
                val filterDate = sdf.parse(prefs.minDate)
                if (availDate != null && filterDate != null) {
                    dateMatch = !availDate.before(filterDate)
                }
            } catch (e: Exception) {}
        }
        return priceMatch && locationMatch && dateMatch
    }
}

data class FilterPreferences(
    val minPrice: Double?,
    val maxPrice: Double?,
    val location: String?,
    val minDate: String?,
    val lastCheckTime: Long? = null
)