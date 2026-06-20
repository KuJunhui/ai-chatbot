package com.ai.chatbot.domain.member.controller

import com.ai.chatbot.domain.member.dto.MemberCreateRequest
import com.ai.chatbot.domain.member.dto.MemberResponse
import com.ai.chatbot.domain.member.entity.MemberRole
import com.ai.chatbot.domain.member.service.MemberService
import com.ai.chatbot.global.config.SecurityConfig
import com.ai.chatbot.global.security.JwtAuthenticationFilter
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.BDDMockito.then
import org.mockito.kotlin.any
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.FilterType
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import java.time.Instant

@WebMvcTest(
    controllers = [MemberController::class],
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
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class MemberControllerTest {

    @Autowired
    lateinit var mvc: MockMvc

    @Autowired
    lateinit var objectMapper: ObjectMapper

    @MockitoBean
    lateinit var memberService: MemberService

    @Test
    @DisplayName("POST /api/v1/member/signup → 201 Created & 회원정보 반환")
    fun signUp_success() {
        // given
        val request = MemberCreateRequest(
            email = "test@test.com",
            password = "password123",
            name = "테스트"
        )
        val response = MemberResponse(
            id = 1L,
            email = "test@test.com",
            name = "테스트",
            role = MemberRole.MEMBER,
            createdAt = Instant.now()
        )
        given(memberService.signUp(any())).willReturn(response)

        // when & then
        mvc.perform(
            post("/api/v1/member/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isCreated)
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.email").value("test@test.com"))
            .andExpect(jsonPath("$.name").value("테스트"))
            .andExpect(jsonPath("$.role").value("MEMBER"))

        then(memberService).should().signUp(any())
    }

    @Test
    @DisplayName("POST /api/v1/member/signup → 이메일 누락 시 400 Bad Request")
    fun signUp_missingEmail() {
        val body = mapOf("password" to "password123", "name" to "테스트")

        mvc.perform(
            post("/api/v1/member/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body))
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("POST /api/v1/member/signup → 패스워드 누락 시 400 Bad Request")
    fun signUp_missingPassword() {
        val body = mapOf("email" to "test@test.com", "name" to "테스트")

        mvc.perform(
            post("/api/v1/member/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body))
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("POST /api/v1/member/signup → 이름 누락 시 400 Bad Request")
    fun signUp_missingName() {
        val body = mapOf("email" to "test@test.com", "password" to "password123")

        mvc.perform(
            post("/api/v1/member/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body))
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("POST /api/v1/member/signup → 잘못된 이메일 형식 시 400 Bad Request")
    fun signUp_invalidEmail() {
        val body = mapOf("email" to "invalid-email", "password" to "password123", "name" to "테스트")

        mvc.perform(
            post("/api/v1/member/signup")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body))
        )
            .andExpect(status().isBadRequest)
    }
}
