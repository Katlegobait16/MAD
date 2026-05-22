package com.example.studenthousinggaborone

import com.google.firebase.firestore.IgnoreExtraProperties

@IgnoreExtraProperties
data class Message(
    var sender: String = "",
    var text: String = "",
    var timestamp: Long = 0L
)