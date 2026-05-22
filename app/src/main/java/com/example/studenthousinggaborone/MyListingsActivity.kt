package com.example.studenthousinggaborone

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.studenthousinggaborone.databinding.ActivityMyListingsBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MyListingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMyListingsBinding
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private val adapter = ProviderListingAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMyListingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.rvProviderListings.layoutManager = LinearLayoutManager(this)
        binding.rvProviderListings.adapter = adapter

        loadProviderListings()
    }

    private fun loadProviderListings() {
        val email = auth.currentUser?.email ?: return

        db.collection("listings")
            .whereEqualTo("providerEmail", email)
            .get()
            .addOnSuccessListener { result ->
                val listings = result.map { doc ->
                    doc.toObject(Listing::class.java).apply { id = doc.id }
                }
                adapter.submitList(listings)
                binding.tvEmpty.visibility = if (listings.isEmpty()) View.VISIBLE else View.GONE
                binding.rvProviderListings.visibility = if (listings.isEmpty()) View.GONE else View.VISIBLE
            }
            .addOnFailureListener {
                binding.tvEmpty.text = "❌ Failed to load listings"
                binding.tvEmpty.visibility = View.VISIBLE
            }
    }
}

class ProviderListingAdapter : RecyclerView.Adapter<ProviderListingAdapter.ViewHolder>() {
    private val listings = mutableListOf<Listing>()

    fun submitList(newListings: List<Listing>) {
        listings.clear()
        listings.addAll(newListings)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_provider_listing, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val listing = listings[position]
        holder.title.text = listing.title
        holder.details.text = "Status: ${listing.status} | Location: ${listing.location}"

        holder.chatBtn.setOnClickListener {
            val intent = Intent(holder.itemView.context, ChatActivity::class.java)
            intent.putExtra("LISTING_ID", listing.id)
            holder.itemView.context.startActivity(intent)
        }
    }

    override fun getItemCount() = listings.size

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val title: TextView = view.findViewById(R.id.tv_listing_title)
        val details: TextView = view.findViewById(R.id.tv_listing_details)
        val chatBtn: Button = view.findViewById(R.id.btn_open_chat)
    }
}