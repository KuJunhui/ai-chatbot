package com.ai.chatbot.domain.sse.controller

import com.ai.chatbot.domain.sse.service.SseEmitterService
import com.ai.chatbot.global.security.MemberPrincipal
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter

@RestController
@RequestMapping("/api/v1/sse")
class SseController(
    private val sseEmitterService: SseEmitterService,
) {

    @GetMapping("/subscribe/{threadId}", produces = [MediaType.TEXT_EVENT_STREAM_VALUE])
    fun subscribe(
        @PathVariable threadId: Long,
        @AuthenticationPrincipal principal: MemberPrincipal,
        @RequestHeader(value = "Last-Event-ID", required = false) lastEventId: String?,
    ): ResponseEntity<SseEmitter> {
        return ResponseEntity.ok(sseEmitterService.subscribe(threadId, lastEventId))
    }
}
