package com.ai.chatbot.domain.sse.serviceImpl

import com.fasterxml.jackson.databind.ObjectMapper
import com.ai.chatbot.domain.sse.repository.SseEmitterRepositoryImpl
import com.ai.chatbot.domain.sse.service.SseEmitterService
import org.slf4j.LoggerFactory
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Service
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import java.io.IOException

@Service
class SseEmitterServiceImpl(
    private val sseEmitterRepository: SseEmitterRepositoryImpl,
    private val objectMapper: ObjectMapper,
) : SseEmitterService {

    private val log = LoggerFactory.getLogger(javaClass)

    companion object {
        private const val DEFAULT_TIMEOUT = 5L * 60 * 1000 // 5분
    }

    override fun subscribe(threadId: Long, lastEventId: String?): SseEmitter {
        val emitterId = "${threadId}_${System.currentTimeMillis()}"
        val emitter = SseEmitter(DEFAULT_TIMEOUT)

        sseEmitterRepository.save(emitterId, emitter)

        // cleanup 콜백 등록
        emitter.onCompletion { sseEmitterRepository.deleteById(emitterId) }
        emitter.onTimeout { sseEmitterRepository.deleteById(emitterId) }
        emitter.onError { sseEmitterRepository.deleteById(emitterId) }

        // 503 방지를 위한 초기 CONNECT 이벤트
        try {
            emitter.send(
                SseEmitter.event()
                    .id(emitterId)
                    .name("CONNECT")
                    .data("SSE 연결 성공: threadId=$threadId")
            )
        } catch (e: IOException) {
            log.error("SSE CONNECT 이벤트 전송 실패: emitterId=$emitterId", e)
            sseEmitterRepository.deleteById(emitterId)
        }

        // Last-Event-ID가 있으면 놓친 이벤트 재전송
        if (!lastEventId.isNullOrBlank()) {
            replayMissedEvents(threadId, lastEventId, emitter)
        }

        return emitter
    }

    override fun sendToClient(threadId: Long, eventName: String, data: Any) {
        val eventId = "${threadId}_${System.currentTimeMillis()}"

        // Redis에 이벤트 캐시 저장
        val jsonData = objectMapper.writeValueAsString(data)
        sseEmitterRepository.saveEventCache(eventId, jsonData)

        // 해당 threadId의 모든 emitter에 전송
        val emitters = sseEmitterRepository.findAllByThreadId(threadId)
        emitters.forEach { (emitterId, emitter) ->
            try {
                emitter.send(
                    SseEmitter.event()
                        .id(eventId)
                        .name(eventName)
                        .data(jsonData)
                )
            } catch (e: IOException) {
                log.warn("SSE 이벤트 전송 실패, emitter 제거: emitterId=$emitterId", e)
                sseEmitterRepository.deleteById(emitterId)
            }
        }
    }

    @Scheduled(fixedRate = 30_000)
    fun sendHeartbeat() {
        val allEmitters = sseEmitterRepository.getAllEmitters()
        allEmitters.forEach { (emitterId, emitter) ->
            try {
                emitter.send(SseEmitter.event().comment("heartbeat"))
            } catch (e: IOException) {
                sseEmitterRepository.deleteById(emitterId)
            }
        }
    }

    private fun replayMissedEvents(threadId: Long, lastEventId: String, emitter: SseEmitter) {
        val cachedEvents = sseEmitterRepository.findAllEventCacheByThreadId(threadId)

        cachedEvents
            .filter { it.key > lastEventId }
            .toSortedMap()
            .forEach { (eventId, data) ->
                try {
                    emitter.send(
                        SseEmitter.event()
                            .id(eventId)
                            .name("MESSAGE")
                            .data(data)
                    )
                } catch (e: IOException) {
                    log.warn("놓친 이벤트 재전송 실패: eventId=$eventId", e)
                }
            }
    }
}
