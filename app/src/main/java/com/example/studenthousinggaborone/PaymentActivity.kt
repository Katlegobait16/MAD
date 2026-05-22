package com.example.studenthousinggaborone

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.studenthousinggaborone.databinding.ActivityPaymentBinding
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Transaction
import java.util.Random
import com.google.firebase.auth.FirebaseAuth

class PaymentActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPaymentBinding
    private lateinit var db: FirebaseFirestore
    private var listingId: String = ""
    private var depositAmount: String = ""
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityPaymentBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        listingId = intent.getStringExtra("LISTING_ID") ?: ""
        val title = intent.getStringExtra("LISTING_TITLE") ?: "Accommodation"
        depositAmount = intent.getStringExtra("DEPOSIT_AMOUNT") ?: "0.00 BWP"

        binding.tvListingTitle.text = title
        binding.tvDepositAmount.text = "Deposit: $depositAmount"

        binding.btnPay.setOnClickListener {
            val cardNumber = binding.etCardNumber.text.toString().trim()
            val expiry = binding.etExpiry.text.toString().trim()
            val cvv = binding.etCvv.text.toString().trim()

            if (cardNumber.length < 16 || expiry.isEmpty() || cvv.length < 3) {
                Toast.makeText(this, "Please fill all card details (use fake data)", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            startPaymentSimulation()
        }
    }

    private fun startPaymentSimulation() {
        binding.progressBar.visibility = android.view.View.VISIBLE
        binding.btnPay.isEnabled = false

        binding.root.postDelayed({

            val listingRef = db.collection("listings").document(listingId)

            db.runTransaction { transaction ->

                val snapshot = transaction.get(listingRef)
                val currentStatus = snapshot.getString("status") ?: "Available"


                if (currentStatus == "Reserved") {
                    throw Exception("This room was just reserved by someone else!")
                }

                transaction.update(listingRef, "status", "Reserved")
                transaction.update(listingRef, "reservedBy", auth.currentUser?.email ?: "unknown")
            }.addOnSuccessListener {
                val refCode = "REF-${System.currentTimeMillis().toString().takeLast(6)}${Random().nextInt(999)}"

                Toast.makeText(
                    this,
                    "Payment Successful!\nReference: $refCode\nRoom is now Reserved.",
                    Toast.LENGTH_LONG
                ).show()

                finish()
            }.addOnFailureListener { e ->
                Toast.makeText(this, "Reservation Failed: ${e.message}", Toast.LENGTH_LONG).show()
            }.addOnCompleteListener {
                binding.progressBar.visibility = android.view.View.GONE
                binding.btnPay.isEnabled = true
            }

        }, 2000)
    }
}