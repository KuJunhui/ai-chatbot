package com.ai.chatbot.domain.chat.thread.dto

import com.ai.chatbot.domain.chat.chatmessage.dto.ChatMessageResponse
import com.ai.chatbot.domain.chat.thread.entity.Thread
import java.time.Instant

data class ThreadResponse(
    val id: Long,
    val lastMessageAt: Instant?,
    val createdAt: Instant?,
    val messages: List<ChatMessageResponse> = emptyList(),
) {
    companion object {
        fun from(thread: Thread) = ThreadResponse(
            id = thread.id,
            lastMessageAt = thread.lastMessageAt,
            createdAt = thread.createdAt,
        )

        fun from(thread: Thread, messages: List<ChatMessageResponse>) = ThreadResponse(
            id = thread.id,
            lastMessageAt = thread.lastMessageAt,
            createdAt = thread.createdAt,
            messages = messages,
        )
    }
}
