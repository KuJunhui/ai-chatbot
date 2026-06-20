package com.ai.chatbot.domain.sse.repository

import org.slf4j.LoggerFactory
import org.springframework.data.redis.core.RedisTemplate
import org.springframework.stereotype.Repository
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap

@Repository
class SseEmitterRepositoryImpl(
    private val redisTemplate: RedisTemplate<String, String>,
) : SseEmitterRepository {

    private val log = LoggerFactory.getLogger(javaClass)

    private val emitters = ConcurrentHashMap<String, SseEmitter>()

    companion object {
        private const val EVENT_CACHE_PREFIX = "sse:event:"
        private val EVENT_CACHE_TTL = Duration.ofMinutes(5)
    }

    override fun save(emitterId: String, emitter: SseEmitter): SseEmitter {
        emitters[emitterId] = emitter
        log.debug("SSE Emitter 저장: id={}", emitterId)
        return emitter
    }

    override fun saveEventCache(eventCacheId: String, event: Any) {
        val key = "$EVENT_CACHE_PREFIX$eventCacheId"
        redisTemplate.opsForValue().set(key, event.toString(), EVENT_CACHE_TTL)
    }

    override fun findAllByThreadId(threadId: Long): Map<String, SseEmitter> {
        val prefix = "${threadId}_"
        return emitters.filter { it.key.startsWith(prefix) }
    }

    override fun findAllEventCacheByThreadId(threadId: Long): Map<String, Any> {
        val pattern = "$EVENT_CACHE_PREFIX${threadId}_*"
        val keys = redisTemplate.scan(
            org.springframework.data.redis.core.ScanOptions.scanOptions()
                .match(pattern)
                .count(100)
                .build()
        ).use { cursor ->
            cursor.asSequence().toList()
        }

        val result = mutableMapOf<String, Any>()
        keys.forEach { key ->
            val value = redisTemplate.opsForValue().get(key)
            if (value != null) {
                val eventId = key.removePrefix(EVENT_CACHE_PREFIX)
                result[eventId] = value
            }
        }
        return result
    }

    override fun deleteById(emitterId: String) {
        emitters.remove(emitterId)
        log.debug("SSE Emitter 삭제: id={}", emitterId)
    }

    fun getAllEmitters(): Map<String, SseEmitter> = emitters.toMap()
}
