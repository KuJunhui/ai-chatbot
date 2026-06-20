package com.ai.chatbot.domain.chat.chatmessage.service

import com.ai.chatbot.domain.chat.chatmessage.dto.ChatMessageResponse
import com.ai.chatbot.domain.chat.chatmessage.dto.SendChatMessageRequest
import com.ai.chatbot.domain.chat.chatmessage.entity.AuthorType
import com.ai.chatbot.domain.chat.chatmessage.entity.ChatMessage
import com.ai.chatbot.domain.chat.chatmessage.entity.ChatModel
import com.ai.chatbot.domain.chat.chatmessage.repository.ChatMessageRepository
import com.ai.chatbot.domain.chat.chatmessage.serviceImpl.ChatMessageServiceImpl
import com.ai.chatbot.domain.chat.thread.entity.Thread
import com.ai.chatbot.domain.chat.thread.service.ThreadService
import com.ai.chatbot.domain.sse.service.SseEmitterService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.ArgumentCaptor
import org.mockito.BDDMockito.*
import org.mockito.Captor
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.times
import org.mockito.kotlin.verify
import org.springframework.ai.chat.client.ChatClient
import org.springframework.ai.chat.client.ChatClient.CallResponseSpec
import org.springframework.ai.chat.client.ChatClient.ChatClientRequestSpec
import org.springframework.ai.chat.messages.Message
import org.springframework.data.domain.Sort
import java.time.Instant

@ExtendWith(MockitoExtension::class)
class ChatMessageServiceTest {

    @Mock
    lateinit var chatMessageRepository: ChatMessageRepository

    @Mock
    lateinit var threadService: ThreadService

    @Mock
    lateinit var sseEmitterService: SseEmitterService

    @Mock
    lateinit var chatClient: ChatClient

    @InjectMocks
    lateinit var chatMessageService: ChatMessageServiceImpl

    // ChatClient chain mocks
    @Mock
    lateinit var promptSpec: ChatClientRequestSpec

    @Mock
    lateinit var callResponseSpec: CallResponseSpec

    @Captor
    lateinit var chatMessageCaptor: ArgumentCaptor<ChatMessage>

    private val memberId = 1L
    private val threadId = 10L
    private lateinit var testThread: Thread

    @BeforeEach
    fun setUp() {
        testThread = Thread(memberId = memberId).apply {
            val idField = this::class.java.superclass.getDeclaredField("id")
            idField.isAccessible = true
            idField.set(this, threadId)
        }
    }

    private fun stubChatClientChain() {
        given(chatClient.prompt()).willReturn(promptSpec)
        given(promptSpec.messages(any<MutableList<Message>>())).willReturn(promptSpec)
        given(promptSpec.user(any<String>())).willReturn(promptSpec)
    }

    private fun createSavedMessage(id: Long, threadId: Long, memberId: Long?, content: String, type: AuthorType): ChatMessage {
        val msg = if (type == AuthorType.USER) ChatMessage.ofUser(threadId, memberId!!, content)
        else ChatMessage.ofBot(threadId, content)
        val idField = msg::class.java.superclass.getDeclaredField("id")
        idField.isAccessible = true
        idField.set(msg, id)
        msg.createdAt = Instant.now()
        return msg
    }

    // =========================================================
    // sendChatMessage (비스트리밍)
    // =========================================================
    @Nested
    @DisplayName("sendChatMessage (비스트리밍)")
    inner class SendChatMessage {

        @Test
        @DisplayName("성공: 사용자 메시지 저장 -> AI 응답 생성 -> 봇 메시지 저장 -> SSE 전송")
        fun success() {
            // given
            val request = SendChatMessageRequest(content = "안녕하세요", isStreaming = false)
            given(threadService.getOrCreateThread(memberId)).willReturn(testThread)
            given(chatMessageRepository.findByThreadIdAndDeletedAtIsNull(eq(threadId), any<Sort>()))
                .willReturn(emptyList())

            val savedUserMsg = createSavedMessage(100L, threadId, memberId, "안녕하세요", AuthorType.USER)
            val savedBotMsg = createSavedMessage(101L, threadId, null, "반갑습니다!", AuthorType.BOT)
            given(chatMessageRepository.save(any<ChatMessage>()))
                .willReturn(savedUserMsg)
                .willReturn(savedBotMsg)

            stubChatClientChain()
            given(promptSpec.call()).willReturn(callResponseSpec)
            given(callResponseSpec.content()).willReturn("반갑습니다!")

            // when
            val result = chatMessageService.sendChatMessage(memberId, request)

            // then
            assertThat(result).isNotNull
            assertThat(result.threadId).isEqualTo(threadId)
            assertThat(result.content).isEqualTo("안녕하세요")
            assertThat(result.authorType).isEqualTo(AuthorType.USER)

            verify(chatMessageRepository, times(2)).save(any<ChatMessage>())
            verify(sseEmitterService, times(2)).sendToClient(eq(threadId), eq("MESSAGE"), any())
        }

        @Test
        @DisplayName("AI 응답이 null이면 기본 메시지로 대체된다")
        fun nullAiResponse_defaultMessage() {
            // given
            val request = SendChatMessageRequest(content = "테스트")
            given(threadService.getOrCreateThread(memberId)).willReturn(testThread)
            given(chatMessageRepository.findByThreadIdAndDeletedAtIsNull(eq(threadId), any<Sort>()))
                .willReturn(emptyList())

            val savedMsg = createSavedMessage(100L, threadId, memberId, "테스트", AuthorType.USER)
            given(chatMessageRepository.save(any<ChatMessage>())).willReturn(savedMsg)

            stubChatClientChain()
            given(promptSpec.call()).willReturn(callResponseSpec)
            given(callResponseSpec.content()).willReturn(null)

            // when
            chatMessageService.sendChatMessage(memberId, request)

            // then
            verify(chatMessageRepository, times(2)).save(chatMessageCaptor.capture())
            val savedBotMessage = chatMessageCaptor.allValues[1]
            assertThat(savedBotMessage.content).isEqualTo("응답을 생성할 수 없습니다.")
            assertThat(savedBotMessage.authorType).isEqualTo(AuthorType.BOT)
        }

        @Test
        @DisplayName("AI 호출 중 예외 발생 시 에러 메시지가 저장된다")
        fun aiException_errorMessageSaved() {
            // given
            val request = SendChatMessageRequest(content = "에러 테스트")
            given(threadService.getOrCreateThread(memberId)).willReturn(testThread)
            given(chatMessageRepository.findByThreadIdAndDeletedAtIsNull(eq(threadId), any<Sort>()))
                .willReturn(emptyList())

            val savedUserMsg = createSavedMessage(100L, threadId, memberId, "에러 테스트", AuthorType.USER)
            val savedErrorMsg = createSavedMessage(101L, threadId, null, "AI 응답 생성에 실패했습니다. 다시 시도해 주세요.", AuthorType.BOT)
            given(chatMessageRepository.save(any<ChatMessage>()))
                .willReturn(savedUserMsg)
                .willReturn(savedErrorMsg)

            stubChatClientChain()
            given(promptSpec.call()).willThrow(RuntimeException("OpenAI API error"))

            // when
            val result = chatMessageService.sendChatMessage(memberId, request)

            // then
            assertThat(result).isNotNull
            verify(chatMessageRepository, times(2)).save(chatMessageCaptor.capture())
            val errorMessage = chatMessageCaptor.allValues[1]
            assertThat(errorMessage.content).isEqualTo("AI 응답 생성에 실패했습니다. 다시 시도해 주세요.")
        }

        @Test
        @DisplayName("model 파라미터가 설정되면 해당 모델로 요청한다")
        fun customModel() {
            // given
            val request = SendChatMessageRequest(content = "GPT-4o 테스트", model = ChatModel.GPT_4O)
            given(threadService.getOrCreateThread(memberId)).willReturn(testThread)
            given(chatMessageRepository.findByThreadIdAndDeletedAtIsNull(eq(threadId), any<Sort>()))
                .willReturn(emptyList())

            val savedMsg = createSavedMessage(100L, threadId, memberId, "GPT-4o 테스트", AuthorType.USER)
            given(chatMessageRepository.save(any<ChatMessage>())).willReturn(savedMsg)

            stubChatClientChain()
            given(promptSpec.options(any())).willReturn(promptSpec)
            given(promptSpec.call()).willReturn(callResponseSpec)
            given(callResponseSpec.content()).willReturn("GPT-4o 응답")

            // when
            chatMessageService.sendChatMessage(memberId, request)

            // then
            verify(promptSpec).options(any())
        }

        @Test
        @DisplayName("이전 대화 이력이 프롬프트에 포함된다")
        fun chatHistoryIncludedInPrompt() {
            // given
            val request = SendChatMessageRequest(content = "후속 질문")
            given(threadService.getOrCreateThread(memberId)).willReturn(testThread)

            val history = listOf(
                ChatMessage.ofUser(threadId, memberId, "이전 질문").apply { createdAt = Instant.now().minusSeconds(60) },
                ChatMessage.ofBot(threadId, "이전 답변").apply { createdAt = Instant.now().minusSeconds(30) },
            )
            given(chatMessageRepository.findByThreadIdAndDeletedAtIsNull(eq(threadId), any<Sort>()))
                .willReturn(history)

            val savedMsg = createSavedMessage(100L, threadId, memberId, "후속 질문", AuthorType.USER)
            given(chatMessageRepository.save(any<ChatMessage>())).willReturn(savedMsg)

            stubChatClientChain()
            given(promptSpec.call()).willReturn(callResponseSpec)
            given(callResponseSpec.content()).willReturn("후속 답변")

            // when
            chatMessageService.sendChatMessage(memberId, request)

            // then
            @Suppress("UNCHECKED_CAST")
            val messagesCaptor = ArgumentCaptor.forClass(MutableList::class.java) as ArgumentCaptor<MutableList<Message>>
            verify(promptSpec).messages(messagesCaptor.capture())
            assertThat(messagesCaptor.value).hasSize(2)
        }

        @Test
        @DisplayName("isStreaming 기본값은 false이다")
        fun defaultStreamingIsFalse() {
            val request = SendChatMessageRequest(content = "테스트")
            assertThat(request.isStreaming).isFalse()
        }

        @Test
        @DisplayName("model 기본값은 null이다")
        fun defaultModelIsNull() {
            val request = SendChatMessageRequest(content = "테스트")
            assertThat(request.model).isNull()
        }
    }

    // =========================================================
    // sendChatMessageStream (스트리밍)
    // =========================================================
    @Nested
    @DisplayName("sendChatMessageStream (스트리밍)")
    inner class SendChatMessageStream {

        @Test
        @DisplayName("SseEmitter를 반환한다")
        fun returnsSseEmitter() {
            // given
            val request = SendChatMessageRequest(content = "스트리밍 테스트", isStreaming = true)
            given(threadService.getOrCreateThread(memberId)).willReturn(testThread)
            given(chatMessageRepository.findByThreadIdAndDeletedAtIsNull(eq(threadId), any<Sort>()))
                .willReturn(emptyList())

            val savedMsg = createSavedMessage(100L, threadId, memberId, "스트리밍 테스트", AuthorType.USER)
            given(chatMessageRepository.save(any<ChatMessage>())).willReturn(savedMsg)

            val streamSpec = mock(ChatClient.StreamResponseSpec::class.java)
            val flux = reactor.core.publisher.Flux.just("청크1", "청크2")

            stubChatClientChain()
            given(promptSpec.stream()).willReturn(streamSpec)
            given(streamSpec.content()).willReturn(flux)

            // when
            val emitter = chatMessageService.sendChatMessageStream(memberId, request)

            // then
            assertThat(emitter).isNotNull
            assertThat(emitter.timeout).isEqualTo(60_000L)
        }

        @Test
        @DisplayName("사용자 메시지가 저장된다")
        fun userMessageIsSaved() {
            // given
            val request = SendChatMessageRequest(content = "저장 테스트", isStreaming = true)
            given(threadService.getOrCreateThread(memberId)).willReturn(testThread)
            given(chatMessageRepository.findByThreadIdAndDeletedAtIsNull(eq(threadId), any<Sort>()))
                .willReturn(emptyList())

            val savedMsg = createSavedMessage(100L, threadId, memberId, "저장 테스트", AuthorType.USER)
            given(chatMessageRepository.save(any<ChatMessage>())).willReturn(savedMsg)

            val streamSpec = mock(ChatClient.StreamResponseSpec::class.java)
            val flux = reactor.core.publisher.Flux.empty<String>()

            stubChatClientChain()
            given(promptSpec.stream()).willReturn(streamSpec)
            given(streamSpec.content()).willReturn(flux)

            // when
            chatMessageService.sendChatMessageStream(memberId, request)

            // then
            verify(chatMessageRepository).save(chatMessageCaptor.capture())
            val captured = chatMessageCaptor.value
            assertThat(captured.threadId).isEqualTo(threadId)
            assertThat(captured.memberId).isEqualTo(memberId)
            assertThat(captured.content).isEqualTo("저장 테스트")
            assertThat(captured.authorType).isEqualTo(AuthorType.USER)
        }

        @Test
        @DisplayName("threadService.updateLastMessageAt이 호출된다")
        fun updatesLastMessageAt() {
            // given
            val request = SendChatMessageRequest(content = "시간 업데이트 테스트", isStreaming = true)
            given(threadService.getOrCreateThread(memberId)).willReturn(testThread)
            given(chatMessageRepository.findByThreadIdAndDeletedAtIsNull(eq(threadId), any<Sort>()))
                .willReturn(emptyList())

            val savedMsg = createSavedMessage(100L, threadId, memberId, "시간 업데이트 테스트", AuthorType.USER)
            given(chatMessageRepository.save(any<ChatMessage>())).willReturn(savedMsg)

            val streamSpec = mock(ChatClient.StreamResponseSpec::class.java)
            val flux = reactor.core.publisher.Flux.empty<String>()

            stubChatClientChain()
            given(promptSpec.stream()).willReturn(streamSpec)
            given(streamSpec.content()).willReturn(flux)

            // when
            chatMessageService.sendChatMessageStream(memberId, request)

            // then
            verify(threadService).updateLastMessageAt(threadId)
        }
    }

    // =========================================================
    // ChatMessage Entity
    // =========================================================
    @Nested
    @DisplayName("ChatMessage 엔티티")
    inner class ChatMessageEntity {

        @Test
        @DisplayName("ofUser: USER 타입으로 생성된다")
        fun ofUser() {
            val msg = ChatMessage.ofUser(1L, 2L, "유저 메시지")
            assertThat(msg.threadId).isEqualTo(1L)
            assertThat(msg.memberId).isEqualTo(2L)
            assertThat(msg.content).isEqualTo("유저 메시지")
            assertThat(msg.authorType).isEqualTo(AuthorType.USER)
        }

        @Test
        @DisplayName("ofBot: BOT 타입으로 생성되고 memberId는 null이다")
        fun ofBot() {
            val msg = ChatMessage.ofBot(1L, "봇 메시지")
            assertThat(msg.threadId).isEqualTo(1L)
            assertThat(msg.memberId).isNull()
            assertThat(msg.content).isEqualTo("봇 메시지")
            assertThat(msg.authorType).isEqualTo(AuthorType.BOT)
        }
    }

    // =========================================================
    // ChatMessageResponse DTO
    // =========================================================
    @Nested
    @DisplayName("ChatMessageResponse DTO")
    inner class ChatMessageResponseTest {

        @Test
        @DisplayName("ChatMessage에서 올바르게 변환된다")
        fun fromEntity() {
            val msg = ChatMessage.ofUser(10L, 5L, "테스트 내용").apply {
                val idField = this::class.java.superclass.getDeclaredField("id")
                idField.isAccessible = true
                idField.set(this, 42L)
                createdAt = Instant.parse("2024-01-01T00:00:00Z")
            }

            val response = ChatMessageResponse.from(msg)

            assertThat(response.id).isEqualTo(42L)
            assertThat(response.threadId).isEqualTo(10L)
            assertThat(response.memberId).isEqualTo(5L)
            assertThat(response.content).isEqualTo("테스트 내용")
            assertThat(response.authorType).isEqualTo(AuthorType.USER)
            assertThat(response.createdAt).isEqualTo(Instant.parse("2024-01-01T00:00:00Z"))
        }
    }
}
