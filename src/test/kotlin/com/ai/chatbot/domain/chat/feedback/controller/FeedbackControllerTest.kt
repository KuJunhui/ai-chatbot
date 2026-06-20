package com.ai.chatbot.domain.chat.feedback.controller

import com.ai.chatbot.domain.chat.feedback.dto.FeedbackCreateRequest
import com.ai.chatbot.domain.chat.feedback.dto.FeedbackResponse
import com.ai.chatbot.domain.chat.feedback.dto.FeedbackStatusUpdateRequest
import com.ai.chatbot.domain.chat.feedback.entity.FeedbackStatus
import com.ai.chatbot.domain.chat.feedback.service.FeedbackService
import com.ai.chatbot.domain.member.entity.MemberRole
import com.ai.chatbot.global.common.response.PageResponse
import com.ai.chatbot.global.config.SecurityConfig
import com.ai.chatbot.global.security.JwtAuthenticationFilter
import com.ai.chatbot.global.security.MemberPrincipal
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.BDDMockito.then
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.FilterType
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import java.time.Instant

@WebMvcTest(
    controllers = [FeedbackController::class],
    excludeFilters = [
        ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = [JwtAuthenticationFilter::class, SecurityConfig::class]
        )
    ],
)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class FeedbackControllerTest {

    @Autowired
    lateinit var mvc: MockMvc

    @Autowired
    lateinit var objectMapper: ObjectMapper

    @MockitoBean
    lateinit var feedbackService: FeedbackService

    private fun authOf(id: Long = 1L, role: MemberRole = MemberRole.MEMBER): UsernamePasswordAuthenticationToken {
        val principal = MemberPrincipal(
            id = id,
            email = "user$id@test.com",
            name = "유저$id",
            role = role,
            _password = "encoded",
        )
        return UsernamePasswordAuthenticationToken(principal, null, principal.authorities)
    }

    @Test
    @DisplayName("POST /api/v1/feedback → 201 Created & 피드백 반환")
    fun createFeedback_success() {
        // given
        val request = FeedbackCreateRequest(threadId = 1L, isPositive = true)
        val response = FeedbackResponse(
            id = 1L,
            memberId = 1L,
            threadId = 1L,
            isPositive = true,
            status = FeedbackStatus.PENDING,
            createdAt = Instant.now(),
        )
        given(feedbackService.createFeedback(any(), any())).willReturn(response)

        // when & then
        mvc.perform(
            post("/api/v1/feedback")
                .with(authentication(authOf()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.id").value(1))
            .andExpect(jsonPath("$.data.isPositive").value(true))
            .andExpect(jsonPath("$.data.status").value("PENDING"))

        then(feedbackService).should().createFeedback(any(), any())
    }

    @Test
    @DisplayName("POST /api/v1/feedback → threadId 누락 시 400 Bad Request")
    fun createFeedback_missingThreadId() {
        val body = mapOf("isPositive" to true)

        mvc.perform(
            post("/api/v1/feedback")
                .with(authentication(authOf()))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body))
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("GET /api/v1/feedback → 200 OK & 피드백 목록 반환")
    fun getFeedbacks_success() {
        // given
        val feedbackResponse = FeedbackResponse(
            id = 1L,
            memberId = 1L,
            threadId = 1L,
            isPositive = true,
            status = FeedbackStatus.PENDING,
            createdAt = Instant.now(),
        )
        val pageResponse = PageResponse.of(listOf(feedbackResponse), 20, false, null)
        given(feedbackService.getFeedbacks(any(), any(), any(), any(), any())).willReturn(pageResponse)

        // when & then
        mvc.perform(
            get("/api/v1/feedback")
                .with(authentication(authOf()))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data[0].id").value(1))
            .andExpect(jsonPath("$.page.hasNext").value(false))

        then(feedbackService).should().getFeedbacks(any(), any(), any(), any(), any())
    }

    @Test
    @DisplayName("PATCH /api/v1/feedback/{id}/status → 200 OK & 상태 변경 반환")
    fun updateFeedbackStatus_success() {
        // given
        val request = FeedbackStatusUpdateRequest(status = FeedbackStatus.RESOLVED)
        val response = FeedbackResponse(
            id = 1L,
            memberId = 1L,
            threadId = 1L,
            isPositive = true,
            status = FeedbackStatus.RESOLVED,
            createdAt = Instant.now(),
        )
        given(feedbackService.updateFeedbackStatus(any(), eq(1L), any())).willReturn(response)

        // when & then
        mvc.perform(
            patch("/api/v1/feedback/1/status")
                .with(authentication(authOf(99L, MemberRole.ADMIN)))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.status").value("RESOLVED"))

        then(feedbackService).should().updateFeedbackStatus(any(), eq(1L), any())
    }
}
