package com.ai.chatbot.domain.auth.controller

import com.ai.chatbot.domain.auth.dto.LoginRequest
import com.ai.chatbot.domain.auth.dto.LoginResponse
import com.ai.chatbot.domain.auth.service.AuthService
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

@WebMvcTest(
    controllers = [AuthController::class],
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
class AuthControllerTest {

    @Autowired
    lateinit var mvc: MockMvc

    @Autowired
    lateinit var objectMapper: ObjectMapper

    @MockitoBean
    lateinit var authService: AuthService

    @Test
    @DisplayName("POST /api/v1/auth/login → 200 OK & accessToken, refreshToken 반환")
    fun login_success() {
        // given
        val request = LoginRequest(email = "test@test.com", password = "password123")
        val response = LoginResponse(accessToken = "access-token-aaa", refreshToken = "refresh-token-bbb")
        given(authService.login(any())).willReturn(response)

        // when & then
        mvc.perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isOk)
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.accessToken").value("access-token-aaa"))
            .andExpect(jsonPath("$.refreshToken").value("refresh-token-bbb"))

        then(authService).should().login(any())
    }

    @Test
    @DisplayName("POST /api/v1/auth/login → 이메일 누락 시 400 Bad Request")
    fun login_missingEmail() {
        val body = mapOf("password" to "password123")

        mvc.perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body))
        )
            .andExpect(status().isBadRequest)
    }

    @Test
    @DisplayName("POST /api/v1/auth/login → 패스워드 누락 시 400 Bad Request")
    fun login_missingPassword() {
        val body = mapOf("email" to "test@test.com")

        mvc.perform(
            post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body))
        )
            .andExpect(status().isBadRequest)
    }
}
