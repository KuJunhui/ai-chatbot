package com.ai.chatbot.domain.chat.chatmessage.service

import com.ai.chatbot.domain.chat.chatmessage.dto.ChatMessageResponse
import com.ai.chatbot.domain.chat.chatmessage.dto.SendChatMessageRequest
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter

interface ChatMessageService {

    fun sendChatMessage(memberId: Long, request: SendChatMessageRequest): ChatMessageResponse

    fun sendChatMessageStream(memberId: Long, request: SendChatMessageRequest): SseEmitter
}
