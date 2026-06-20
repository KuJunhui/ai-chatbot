package com.ai.chatbot.domain.chat.thread.entity

data class ThreadPage(
    val cursor: String? = null,
    val size: Int = MAX_PAGE_SIZE,
    val sort: String = "DESC",
    val messageSize: Int = DEFAULT_MESSAGE_SIZE,
) {
    companion object {
        const val MAX_PAGE_SIZE = 15
        const val DEFAULT_MESSAGE_SIZE = 20
        const val MAX_MESSAGE_SIZE = 50
    }
}
