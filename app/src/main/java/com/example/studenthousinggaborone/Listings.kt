package com.example.studenthousinggaborone

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class Listing(
    var id: String = "",
    var title: String = "",
    var price: Double = 0.0,
    var location: String = "",
    var type: String = "",
    var amenities: String = "",
    var availabilityDate: String = "",
    var depositAmount: Double = 0.0,
    var imageUrl: String = "",
    var status: String = "Available",
    var providerEmail: String = "",
    var latitude: Double = -24.6537,
    var longitude: Double = 25.9262,
    var reservedBy: String = "",
    var createdAt: Long = 0L
)