package com.ai.chatbot.domain.chat.chatmessage.dto

import com.ai.chatbot.domain.chat.chatmessage.entity.ChatModel
import jakarta.validation.constraints.NotBlank

data class SendChatMessageRequest(
    @field:NotBlank(message = "메시지 내용은 비어있을 수 없습니다.")
    val content: String,
    val isStreaming: Boolean = false,
    val model: ChatModel? = null,
)
