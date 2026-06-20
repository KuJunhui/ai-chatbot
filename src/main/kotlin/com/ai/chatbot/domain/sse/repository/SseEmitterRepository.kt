package com.ai.chatbot.domain.sse.repository

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter

interface SseEmitterRepository {

    fun save(emitterId: String, emitter: SseEmitter): SseEmitter

    fun saveEventCache(eventCacheId: String, event: Any)

    fun findAllByThreadId(threadId: Long): Map<String, SseEmitter>

    fun findAllEventCacheByThreadId(threadId: Long): Map<String, Any>

    fun deleteById(emitterId: String)
}
