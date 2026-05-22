package com.example.studenthousinggaborone

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView

class ListingAdapter : ListAdapter<Listing, ListingAdapter.ListingViewHolder>(DiffCallback()) {

    private var onItemClick: ((String) -> Unit)? = null

    fun setOnItemClickListener(listener: (String) -> Unit) {
        onItemClick = listener
    }

    class DiffCallback : DiffUtil.ItemCallback<Listing>() {
        override fun areItemsTheSame(oldItem: Listing, newItem: Listing): Boolean = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Listing, newItem: Listing): Boolean = oldItem == newItem
    }

    class ListingViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ivImage: ImageView = view.findViewById(R.id.iv_listing_image)
        val tvTitle: TextView = view.findViewById(R.id.tv_title)
        val tvPrice: TextView = view.findViewById(R.id.tv_price)
        val tvLocation: TextView = view.findViewById(R.id.tv_location)
        val tvDetails: TextView = view.findViewById(R.id.tv_details)
        val tvDeposit: TextView = view.findViewById(R.id.tv_deposit)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ListingViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_listing, parent, false)
        return ListingViewHolder(view)
    }

    override fun onBindViewHolder(holder: ListingViewHolder, position: Int) {
        val listing = getItem(position)
        holder.tvTitle.text = listing.title
        holder.tvPrice.text = String.format("%.2f BWP", listing.price)
        holder.tvLocation.text = "📍 ${listing.location}"
        holder.tvDetails.text = "${listing.type} • Available: ${listing.availabilityDate}"
        holder.tvDeposit.text = "Deposit: ${String.format("%.2f BWP", listing.depositAmount)}"

        holder.itemView.setOnClickListener {
            onItemClick?.invoke(listing.id)
        }
    }
}