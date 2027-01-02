package com.example.smartmart.feature.chatbot.data.dto

import com.google.gson.annotations.SerializedName

data class ChatRequest(
    val question: String,
    @SerializedName("top_k") val topK: Int = 3
)

data class SourceDocument(
    @SerializedName("product_id") val productId: Long,
    @SerializedName("product_name") val productName: String,
    val score: Double,
    val snippet: String
)

data class ChatResponse(
    val answer: String,
    val sources: List<SourceDocument>
)
