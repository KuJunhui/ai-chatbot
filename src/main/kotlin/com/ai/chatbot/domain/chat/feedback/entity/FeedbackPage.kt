package com.ai.chatbot.domain.chat.feedback.entity

data class FeedbackPage(
    val cursor: String? = null,
    val size: Int = MAX_PAGE_SIZE,
    val sort: String = "DESC",
    val isPositive: Boolean? = null,
) {
    companion object {
        const val MAX_PAGE_SIZE = 20
    }
}
