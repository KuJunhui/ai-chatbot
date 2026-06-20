package com.ai.chatbot.domain.chat.chatmessage.controller

import com.ai.chatbot.domain.chat.chatmessage.dto.ChatMessageResponse
import com.ai.chatbot.domain.chat.chatmessage.entity.AuthorType
import com.ai.chatbot.domain.chat.chatmessage.service.ChatMessageService
import com.ai.chatbot.domain.member.entity.MemberRole
import com.ai.chatbot.global.config.SecurityConfig
import com.ai.chatbot.global.exception.GlobalExceptionHandler
import com.ai.chatbot.global.security.JwtAuthenticationFilter
import com.ai.chatbot.global.security.MemberPrincipal
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.BDDMockito.then
import org.mockito.kotlin.any
import org.mockito.kotlin.never
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.FilterType
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter
import java.time.Instant

@WebMvcTest(
    controllers = [ChatMessageController::class],
    excludeFilters = [
        ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = [JwtAuthenticationFilter::class, SecurityConfig::class]
        )
    ],
    excludeAutoConfiguration = [
        SecurityAutoConfiguration::class,
        SecurityFilterAutoConfiguration::class
    ]
)
@Import(GlobalExceptionHandler::class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class ChatMessageControllerTest {

    @Autowired
    lateinit var mvc: MockMvc

    @Autowired
    lateinit var objectMapper: ObjectMapper

    @MockitoBean
    lateinit var chatMessageService: ChatMessageService

    private val memberPrincipal = MemberPrincipal(
        id = 1L, email = "user@test.com", name = "유저", role = MemberRole.MEMBER, _password = "encoded"
    )

    private fun withAuth(request: org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder) =
        request.with { req ->
            req.userPrincipal = UsernamePasswordAuthenticationToken(
                memberPrincipal, null, listOf(SimpleGrantedAuthority("ROLE_MEMBER"))
            )
            req
        }

    // =========================================================
    // POST /api/v1/chat-message/chat (비스트리밍)
    // =========================================================
    @Nested
    @DisplayName("POST /api/v1/chat-message/chat (비스트리밍)")
    inner class NonStreaming {

        @Test
        @DisplayName("200 OK & ChatMessageResponse 반환")
        fun success() {
            val now = Instant.now()
            val response = ChatMessageResponse(
                id = 1L, threadId = 10L, memberId = 1L,
                content = "안녕하세요", authorType = AuthorType.USER, createdAt = now,
            )
            given(chatMessageService.sendChatMessage(any(), any())).willReturn(response)

            val body = mapOf("content" to "안녕하세요")

            mvc.perform(
                withAuth(
                    post("/api/v1/chat-message/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body))
                )
            )
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.threadId").value(10))
                .andExpect(jsonPath("$.content").value("안녕하세요"))
                .andExpect(jsonPath("$.authorType").value("USER"))

            then(chatMessageService).should().sendChatMessage(any(), any())
            then(chatMessageService).should(never()).sendChatMessageStream(any(), any())
        }

        @Test
        @DisplayName("isStreaming=false 명시 -> sendChatMessage 호출")
        fun explicitNonStreaming() {
            val response = ChatMessageResponse(
                id = 1L, threadId = 10L, memberId = 1L,
                content = "테스트", authorType = AuthorType.USER, createdAt = Instant.now(),
            )
            given(chatMessageService.sendChatMessage(any(), any())).willReturn(response)

            val body = mapOf("content" to "테스트", "isStreaming" to false)

            mvc.perform(
                withAuth(
                    post("/api/v1/chat-message/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body))
                )
            )
                .andExpect(status().isOk)

            then(chatMessageService).should().sendChatMessage(any(), any())
            then(chatMessageService).should(never()).sendChatMessageStream(any(), any())
        }

        @Test
        @DisplayName("model 파라미터를 전달할 수 있다")
        fun withModelParam() {
            val response = ChatMessageResponse(
                id = 1L, threadId = 10L, memberId = 1L,
                content = "모델 테스트", authorType = AuthorType.USER, createdAt = Instant.now(),
            )
            given(chatMessageService.sendChatMessage(any(), any())).willReturn(response)

            val body = mapOf("content" to "모델 테스트", "model" to "GPT_4O")

            mvc.perform(
                withAuth(
                    post("/api/v1/chat-message/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body))
                )
            )
                .andExpect(status().isOk)

            then(chatMessageService).should().sendChatMessage(any(), any())
        }
    }

    // =========================================================
    // POST /api/v1/chat-message/chat (스트리밍)
    // =========================================================
    @Nested
    @DisplayName("POST /api/v1/chat-message/chat (스트리밍)")
    inner class Streaming {

        @Test
        @DisplayName("isStreaming=true -> sendChatMessageStream 호출")
        fun streamingMode() {
            val emitter = SseEmitter(60_000L)
            given(chatMessageService.sendChatMessageStream(any(), any())).willReturn(emitter)

            val body = mapOf("content" to "스트리밍 테스트", "isStreaming" to true)

            mvc.perform(
                withAuth(
                    post("/api/v1/chat-message/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body))
                )
            )
                .andExpect(status().isOk)

            then(chatMessageService).should().sendChatMessageStream(any(), any())
            then(chatMessageService).should(never()).sendChatMessage(any(), any())
        }
    }

    // =========================================================
    // Validation (검증)
    // =========================================================
    @Nested
    @DisplayName("요청 검증")
    inner class Validation {

        @Test
        @DisplayName("content가 비어있으면 400 Bad Request")
        fun emptyContent_badRequest() {
            val body = mapOf("content" to "")

            mvc.perform(
                withAuth(
                    post("/api/v1/chat-message/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body))
                )
            )
                .andExpect(status().isBadRequest)
        }

        @Test
        @DisplayName("content가 공백만 있으면 400 Bad Request")
        fun blankContent_badRequest() {
            val body = mapOf("content" to "   ")

            mvc.perform(
                withAuth(
                    post("/api/v1/chat-message/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body))
                )
            )
                .andExpect(status().isBadRequest)
        }

        @Test
        @DisplayName("content가 누락되면 400 Bad Request")
        fun missingContent_badRequest() {
            val body = mapOf("isStreaming" to false)

            mvc.perform(
                withAuth(
                    post("/api/v1/chat-message/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body))
                )
            )
                .andExpect(status().isBadRequest)
        }

        @Test
        @DisplayName("요청 본문이 없으면 400 Bad Request")
        fun noBody_badRequest() {
            mvc.perform(
                withAuth(
                    post("/api/v1/chat-message/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                )
            )
                .andExpect(status().isBadRequest)
        }
    }
}
