package com.ai.chatbot.domain.auth.service

import com.ai.chatbot.domain.auth.dto.LoginRequest
import com.ai.chatbot.domain.auth.serviceImpl.AuthServiceImpl
import com.ai.chatbot.domain.report.repository.ActivityLogRepository
import com.ai.chatbot.support.TestContainersConfig
import com.ai.chatbot.domain.member.entity.Member
import com.ai.chatbot.domain.member.repository.MemberRepository
import com.ai.chatbot.global.security.JwtTokenProvider
import com.ai.chatbot.global.exception.ReturnCode
import com.ai.chatbot.global.exception.ServiceException
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.BDDMockito.then
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.context.annotation.Import
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import java.time.Duration

@DataJpaTest
@ActiveProfiles("test")
@Import(TestContainersConfig::class, AuthServiceImpl::class, com.ai.chatbot.global.config.JpaConfig::class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class AuthServiceTest {

    // ===== Real Repositories =====
    @Autowired
    lateinit var memberRepository: MemberRepository

    // ===== SUT =====
    @Autowired
    lateinit var authService: AuthServiceImpl

    @Autowired
    lateinit var activityLogRepository: ActivityLogRepository

    // ===== External boundaries (mock) =====
    @MockitoBean
    lateinit var jwtTokenProvider: JwtTokenProvider

    @MockitoBean
    lateinit var refreshTokenService: RefreshTokenService

    @MockitoBean
    lateinit var passwordEncoder: PasswordEncoder

    @AfterEach
    fun cleanup() {
        activityLogRepository.deleteAll()
        memberRepository.deleteAll()
    }

    // ===== Helpers =====
    private fun persistMember(email: String, encodedPassword: String): Member {
        val member = Member(
            email = email,
            password = encodedPassword,
            name = "테스트"
        )
        return memberRepository.saveAndFlush(member)
    }

    // =========================================================
    // login
    // =========================================================
    @Nested
    inner class Login {

        @Test
        @DisplayName("성공: 이메일로 멤버 조회 후 Access/Refresh 토큰 발급 + RefreshToken Redis 저장")
        fun success() {
            // given
            val email = "test@test.com"
            persistMember(email, "encoded-password")
            given(passwordEncoder.matches(eq("rawPassword"), eq("encoded-password"))).willReturn(true)
            given(jwtTokenProvider.accessTokenExpiration).willReturn(Duration.ofMinutes(30))
            given(jwtTokenProvider.refreshTokenExpiration).willReturn(Duration.ofDays(30))
            given(jwtTokenProvider.generateToken(eq(email), eq("ACCESS"), any()))
                .willReturn("access-token-123")
            given(jwtTokenProvider.generateToken(eq(email), eq("REFRESH"), any()))
                .willReturn("refresh-token-456")

            val request = LoginRequest(email = email, password = "rawPassword")

            // when
            val response = authService.login(request)

            // then
            assertThat(response.accessToken).isEqualTo("access-token-123")
            assertThat(response.refreshToken).isEqualTo("refresh-token-456")
            then(jwtTokenProvider).should().generateToken(eq(email), eq("ACCESS"), any())
            then(jwtTokenProvider).should().generateToken(eq(email), eq("REFRESH"), any())
            then(refreshTokenService).should().saveRefreshToken(eq(email), eq("refresh-token-456"), any())
        }

        @Test
        @DisplayName("실패: 존재하지 않는 이메일이면 예외")
        fun userNotFound() {
            // given
            val request = LoginRequest(email = "notfound@test.com", password = "password")

            // when & then
            assertThatThrownBy { authService.login(request) }
                .isInstanceOf(ServiceException::class.java)
                .extracting("returnCode").isEqualTo(ReturnCode.INVALID_CREDENTIALS)

            then(jwtTokenProvider).should(never()).generateToken(any(), any(), any())
            then(refreshTokenService).should(never()).saveRefreshToken(any(), any(), any())
        }

        @Test
        @DisplayName("실패: 패스워드가 일치하지 않으면 예외")
        fun wrongPassword() {
            // given
            val email = "test@test.com"
            persistMember(email, "encoded-password")
            given(passwordEncoder.matches(eq("wrongPassword"), eq("encoded-password"))).willReturn(false)

            val request = LoginRequest(email = email, password = "wrongPassword")

            // when & then
            assertThatThrownBy { authService.login(request) }
                .isInstanceOf(ServiceException::class.java)
                .extracting("returnCode").isEqualTo(ReturnCode.INVALID_CREDENTIALS)

            then(jwtTokenProvider).should(never()).generateToken(any(), any(), any())
            then(refreshTokenService).should(never()).saveRefreshToken(any(), any(), any())
        }
    }
}
