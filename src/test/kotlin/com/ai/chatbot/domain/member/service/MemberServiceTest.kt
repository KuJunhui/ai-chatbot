package com.ai.chatbot.domain.member.service

import com.ai.chatbot.domain.member.dto.MemberCreateRequest
import com.ai.chatbot.domain.member.entity.MemberRole
import com.ai.chatbot.domain.report.repository.ActivityLogRepository
import com.ai.chatbot.support.TestContainersConfig
import com.ai.chatbot.domain.member.repository.MemberRepository
import com.ai.chatbot.domain.member.serviceImpl.MemberServiceImpl
import com.ai.chatbot.global.exception.ReturnCode
import com.ai.chatbot.global.exception.ServiceException
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.kotlin.any
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.context.annotation.Import
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean

@DataJpaTest
@ActiveProfiles("test")
@Import(TestContainersConfig::class, MemberServiceImpl::class, com.ai.chatbot.global.config.JpaConfig::class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class MemberServiceTest {

    // ===== Real Repositories =====
    @Autowired
    lateinit var memberRepository: MemberRepository

    // ===== SUT =====
    @Autowired
    lateinit var memberService: MemberServiceImpl

    // ===== External boundaries (mock) =====
    @MockitoBean
    lateinit var passwordEncoder: PasswordEncoder

    @Autowired
    lateinit var activityLogRepository: ActivityLogRepository

    @AfterEach
    fun cleanup() {
        activityLogRepository.deleteAll()
        memberRepository.deleteAll()
    }

    // =========================================================
    // signUp
    // =========================================================
    @Nested
    inner class SignUp {

        @Test
        @DisplayName("성공: 회원이 저장되고 필드가 올바르게 채워진다")
        fun success() {
            // given
            given(passwordEncoder.encode(any())).willReturn("encoded-password")
            val request = MemberCreateRequest(
                email = "new@test.com",
                password = "password123",
                name = "테스트"
            )

            // when
            val result = memberService.signUp(request)

            // then
            assertThat(result.id).isNotNull()
            assertThat(result.email).isEqualTo("new@test.com")
            assertThat(result.name).isEqualTo("테스트")
            assertThat(result.role).isEqualTo(MemberRole.MEMBER)
            assertThat(result.createdAt).isNotNull()
            assertThat(memberRepository.findById(result.id)).isPresent
        }

        @Test
        @DisplayName("성공: 패스워드가 인코딩되어 저장된다")
        fun passwordEncoded() {
            // given
            given(passwordEncoder.encode("rawPassword")).willReturn("bcrypt-encoded")
            val request = MemberCreateRequest(
                email = "enc@test.com",
                password = "rawPassword",
                name = "인코딩테스트"
            )

            // when
            memberService.signUp(request)

            // then
            val saved = memberRepository.findByEmail("enc@test.com").orElseThrow()
            assertThat(saved.password).isEqualTo("bcrypt-encoded")
        }

        @Test
        @DisplayName("실패: 이메일 중복 시 예외 발생")
        fun emailDuplicate() {
            // given
            given(passwordEncoder.encode(any())).willReturn("encoded")
            val first = MemberCreateRequest(email = "dup@test.com", password = "pass1234", name = "첫번째")
            memberService.signUp(first)

            val duplicate = MemberCreateRequest(email = "dup@test.com", password = "pass1234", name = "두번째")

            // when & then
            assertThatThrownBy { memberService.signUp(duplicate) }
                .isInstanceOf(ServiceException::class.java)
                .extracting("returnCode").isEqualTo(ReturnCode.EMAIL_ALREADY_EXISTS)
        }
    }
}
