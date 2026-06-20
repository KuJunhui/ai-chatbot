package com.ai.chatbot.domain.chat.chatmessage.dto

import com.ai.chatbot.domain.chat.chatmessage.entity.AuthorType
import com.ai.chatbot.domain.chat.chatmessage.entity.ChatMessage
import java.time.Instant

data class ChatMessageResponse(
    val id: Long,
    val threadId: Long,
    val memberId: Long?,
    val content: String,
    val authorType: AuthorType,
    val createdAt: Instant?,
) {
    companion object {
        fun from(message: ChatMessage) = ChatMessageResponse(
            id = message.id,
            threadId = message.threadId,
            memberId = message.memberId,
            content = message.content,
            authorType = message.authorType,
            createdAt = message.createdAt,
        )
    }
}
