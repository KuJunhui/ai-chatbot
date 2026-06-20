package com.ai.chatbot.domain.chat.chatmessage.controller

import com.ai.chatbot.domain.chat.chatmessage.dto.SendChatMessageRequest
import com.ai.chatbot.domain.chat.chatmessage.service.ChatMessageService
import com.ai.chatbot.global.security.MemberPrincipal
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/chat-message")
class ChatMessageController(
    private val chatMessageService: ChatMessageService,
) {

    @PostMapping("/chat")
    fun sendChatMessage(
        @AuthenticationPrincipal principal: MemberPrincipal,
        @RequestBody @Valid request: SendChatMessageRequest,
    ): Any {
        if (request.isStreaming) {
            return chatMessageService.sendChatMessageStream(principal.id, request)
        }
        return ResponseEntity.ok(chatMessageService.sendChatMessage(principal.id, request))
    }

}
