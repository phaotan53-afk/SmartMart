package com.example.smartmart.feature.chatbot.data.dto

data class ChatRequest(
    val question: String,
    val top_k: Int = 3
)

data class SourceDocument(
    val product_id: Long,
    val product_name: String,
    val score: Double,
    val snippet: String
)

data class ChatResponse(
    val answer: String,
    val sources: List<SourceDocument>
)
