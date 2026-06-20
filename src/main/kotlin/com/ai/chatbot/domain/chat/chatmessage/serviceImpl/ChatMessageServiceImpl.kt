package com.ai.chatbot.domain.chat.chatmessage.serviceImpl

import com.ai.chatbot.domain.chat.chatmessage.dto.ChatMessageResponse
import com.ai.chatbot.domain.chat.chatmessage.dto.SendChatMessageRequest
import com.ai.chatbot.domain.chat.chatmessage.entity.AuthorType
import com.ai.chatbot.domain.chat.chatmessage.entity.ChatMessage
import com.ai.chatbot.domain.chat.chatmessage.entity.ChatModel
import com.ai.chatbot.domain.chat.chatmessage.repository.ChatMessageRepository
import com.ai.chatbot.domain.chat.chatmessage.service.ChatMessageService
import com.ai.chatbot.domain.chat.thread.service.ThreadService
import com.ai.chatbot.domain.sse.service.SseEmitterService
import org.slf4j.LoggerFactory
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.messages.AssistantMessage
import org.springframework.ai.chat.messages.Message
import org.springframework.ai.chat.messages.UserMessage
import org.springframework.ai.openai.OpenAiChatOptions
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import java.io.IOException
import java.time.Instant

@Service
class ChatMessageServiceImpl(
    private val chatMessageRepository: ChatMessageRepository,
    private val threadService: ThreadService,
    private val sseEmitterService: SseEmitterService,
    private val chatClient: ChatClient,
) : ChatMessageService {

    private val log = LoggerFactory.getLogger(javaClass)

    companion object {
        private const val STREAM_TIMEOUT = 60_000L
    }

    @Transactional
    override fun sendChatMessage(memberId: Long, request: SendChatMessageRequest): ChatMessageResponse {
        val thread = threadService.getOrCreateThread(memberId)
        val threadId = thread.id

        // 사용자 메시지 저장
        val userMessage = ChatMessage.ofUser(threadId, memberId, request.content)
        val savedUserMessage = chatMessageRepository.save(userMessage)

        // 스레드 마지막 메시지 시간 업데이트
        thread.updateLastMessageAt(Instant.now())

        // SSE로 사용자 메시지 즉시 전송
        val userResponse = ChatMessageResponse.from(savedUserMessage)
        sseEmitterService.sendToClient(threadId, "MESSAGE", userResponse)

        // AI 응답 생성 및 전송
        try {
            val aiResponseContent = buildPromptSpec(threadId, request.content, request.model)
                .call()
                .content() ?: "응답을 생성할 수 없습니다."

            val botMessage = ChatMessage.ofBot(threadId, aiResponseContent)
            val savedBotMessage = chatMessageRepository.save(botMessage)
            thread.updateLastMessageAt(Instant.now())

            val botResponse = ChatMessageResponse.from(savedBotMessage)
            sseEmitterService.sendToClient(threadId, "MESSAGE", botResponse)
        } catch (e: Exception) {
            log.error("AI 응답 생성 실패: threadId=$threadId", e)
            val errorMessage = ChatMessage.ofBot(threadId, "AI 응답 생성에 실패했습니다. 다시 시도해 주세요.")
            val savedError = chatMessageRepository.save(errorMessage)
            sseEmitterService.sendToClient(threadId, "MESSAGE", ChatMessageResponse.from(savedError))
        }

        return userResponse
    }

    override fun sendChatMessageStream(memberId: Long, request: SendChatMessageRequest): SseEmitter {
        val emitter = SseEmitter(STREAM_TIMEOUT)
        val thread = threadService.getOrCreateThread(memberId)
        val threadId = thread.id

        // 사용자 메시지 저장
        val userMessage = ChatMessage.ofUser(threadId, memberId, request.content)
        val savedUserMessage = chatMessageRepository.save(userMessage)
        threadService.updateLastMessageAt(threadId)

        // SSE로 사용자 메시지 전송
        try {
            val userResponse = ChatMessageResponse.from(savedUserMessage)
            emitter.send(SseEmitter.event().name("USER_MESSAGE").data(userResponse))
        } catch (e: IOException) {
            log.error("SSE 사용자 메시지 전송 실패", e)
        }

        // AI 스트리밍 응답 생성
        val contentBuffer = StringBuilder()
        buildPromptSpec(threadId, request.content, request.model)
            .stream()
            .content()
            .doOnNext { chunk ->
                contentBuffer.append(chunk)
                try {
                    emitter.send(SseEmitter.event().name("STREAM").data(chunk))
                } catch (e: IOException) {
                    log.warn("SSE 스트림 chunk 전송 실패", e)
                }
            }
            .doOnComplete {
                try {
                    val botMessage = ChatMessage.ofBot(threadId, contentBuffer.toString())
                    val savedBotMessage = chatMessageRepository.save(botMessage)
                    threadService.updateLastMessageAt(threadId)

                    val botResponse = ChatMessageResponse.from(savedBotMessage)
                    emitter.send(SseEmitter.event().name("STREAM_END").data(botResponse))
                    emitter.complete()
                } catch (e: Exception) {
                    log.error("스트리밍 완료 처리 실패", e)
                    emitter.completeWithError(e)
                }
            }
            .doOnError { e ->
                log.error("AI 스트리밍 응답 실패: threadId=$threadId", e)
                try {
                    val errorMsg = ChatMessage.ofBot(threadId, "AI 응답 생성에 실패했습니다. 다시 시도해 주세요.")
                    chatMessageRepository.save(errorMsg)
                    emitter.send(SseEmitter.event().name("ERROR").data("AI 응답 생성에 실패했습니다."))
                    emitter.complete()
                } catch (ex: Exception) {
                    emitter.completeWithError(e)
                }
            }
            .subscribe()

        return emitter
    }

    private fun buildPromptSpec(threadId: Long, content: String, model: ChatModel?): ChatClient.ChatClientRequestSpec {
        val history = loadChatHistory(threadId)
        return chatClient.prompt()
            .messages(history)
            .user(content)
            .let { spec ->
                model?.let { spec.options(OpenAiChatOptions.builder().model(it.modelId).build()) } ?: spec
            }
    }

    private fun loadChatHistory(threadId: Long): List<Message> {
        return chatMessageRepository.findByThreadIdAndDeletedAtIsNull(
            threadId, Sort.by(Sort.Direction.ASC, "createdAt")
        ).map { msg ->
            when (msg.authorType) {
                AuthorType.USER -> UserMessage(msg.content)
                AuthorType.BOT -> AssistantMessage(msg.content)
            }
        }
    }
}
