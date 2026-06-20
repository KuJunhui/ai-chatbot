package com.ai.chatbot.domain.sse.service

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter

interface SseEmitterService {

    fun subscribe(threadId: Long, lastEventId: String?): SseEmitter

    fun sendToClient(threadId: Long, eventName: String, data: Any)
}
