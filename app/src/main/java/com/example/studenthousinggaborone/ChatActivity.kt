package com.example.studenthousinggaborone

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.studenthousinggaborone.databinding.ActivityChatBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query

class ChatActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChatBinding
    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()
    private lateinit var listingId: String
    private val messageList = mutableListOf<Message>()
    private val adapter = MessageAdapter(messageList, auth.currentUser?.email ?: "")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChatBinding.inflate(layoutInflater)
        setContentView(binding.root)

        listingId = intent.getStringExtra("LISTING_ID") ?: ""

        binding.rvMessages.layoutManager = LinearLayoutManager(this)
        binding.rvMessages.adapter = adapter

        binding.btnSend.setOnClickListener { sendMessage() }
        listenForMessages()
    }

    private fun sendMessage() {
        val text = binding.etMessage.text.toString().trim()
        if (text.isEmpty()) return

        val sender = auth.currentUser?.email ?: "Anonymous"
        val message = Message(sender = sender, text = text, timestamp = System.currentTimeMillis())

        db.collection("chats").document(listingId).collection("messages")
            .add(message)
            .addOnSuccessListener { binding.etMessage.setText("") }
            .addOnFailureListener { Toast.makeText(this, "Failed to send", Toast.LENGTH_SHORT).show() }
    }

    private fun listenForMessages() {
        db.collection("chats").document(listingId).collection("messages")
            .orderBy("timestamp", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                messageList.clear()
                snapshot?.forEach { doc ->
                    messageList.add(doc.toObject(Message::class.java))
                }
                adapter.notifyDataSetChanged()
                if (messageList.isNotEmpty()) binding.rvMessages.scrollToPosition(messageList.size - 1)
            }
    }
}

class MessageAdapter(
    private val messages: List<Message>,
    private val currentUserEmail: String
) : RecyclerView.Adapter<MessageAdapter.MessageViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_message, parent, false)
        return MessageViewHolder(view)
    }

    override fun onBindViewHolder(holder: MessageViewHolder, position: Int) {
        val msg = messages[position]
        val isMe = msg.sender == currentUserEmail
        holder.textView.text = if (isMe) "You: ${msg.text}" else "${msg.sender.split("@")[0]}: ${msg.text}"

        holder.textView.setPadding(24, 12, 24, 12)
        holder.textView.setTextColor(android.graphics.Color.WHITE)
        holder.textView.setBackgroundColor(if (isMe) 0xFFE91E63.toInt() else 0xFF757575.toInt())
    }

    override fun getItemCount() = messages.size

    class MessageViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val textView: TextView = view.findViewById(R.id.tv_message)
    }
}