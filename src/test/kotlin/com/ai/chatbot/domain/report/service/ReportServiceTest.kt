package com.ai.chatbot.domain.report.service

import com.ai.chatbot.domain.chat.thread.entity.Thread
import com.ai.chatbot.domain.chat.thread.repository.ThreadRepository
import com.ai.chatbot.domain.member.entity.Member
import com.ai.chatbot.domain.member.entity.MemberRole
import com.ai.chatbot.domain.member.repository.MemberRepository
import com.ai.chatbot.domain.report.entity.ActivityLog
import com.ai.chatbot.domain.report.entity.ActivityType
import com.ai.chatbot.domain.report.repository.ActivityLogRepository
import com.ai.chatbot.domain.report.serviceImpl.ReportServiceImpl
import com.ai.chatbot.global.common.utils.RoleValidator
import com.ai.chatbot.global.config.JpaConfig
import com.ai.chatbot.global.exception.ReturnCode
import com.ai.chatbot.global.exception.ServiceException
import com.ai.chatbot.global.security.MemberPrincipal
import com.ai.chatbot.support.TestContainersConfig
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles

@DataJpaTest
@ActiveProfiles("test")
@Import(TestContainersConfig::class, ReportServiceImpl::class, JpaConfig::class, RoleValidator::class)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ReportServiceTest {

    // ===== Real Repositories =====
    @Autowired
    lateinit var activityLogRepository: ActivityLogRepository

    @Autowired
    lateinit var memberRepository: MemberRepository

    @Autowired
    lateinit var threadRepository: ThreadRepository

    // ===== SUT =====
    @Autowired
    lateinit var reportService: ReportServiceImpl

    @AfterEach
    fun cleanup() {
        activityLogRepository.deleteAll()
        threadRepository.deleteAll()
        memberRepository.deleteAll()
    }

    // ===== Helpers =====
    private fun adminPrincipal(memberId: Long = 1L) = MemberPrincipal(
        id = memberId,
        email = "admin@test.com",
        name = "관리자",
        role = MemberRole.ADMIN,
        _password = "encoded",
    )

    private fun memberPrincipal(memberId: Long = 2L) = MemberPrincipal(
        id = memberId,
        email = "user@test.com",
        name = "일반유저",
        role = MemberRole.MEMBER,
        _password = "encoded",
    )

    // =========================================================
    // getActivity
    // =========================================================
    @Nested
    inner class GetActivity {

        @Test
        @DisplayName("성공: 최근 24시간 회원가입, 로그인, 대화 생성 수를 반환한다")
        fun success() {
            // given
            val member = memberRepository.saveAndFlush(
                Member(email = "test@test.com", password = "encoded", name = "테스트")
            )
            activityLogRepository.saveAndFlush(ActivityLog(type = ActivityType.SIGNUP, memberId = member.id))
            activityLogRepository.saveAndFlush(ActivityLog(type = ActivityType.LOGIN, memberId = member.id))
            activityLogRepository.saveAndFlush(ActivityLog(type = ActivityType.LOGIN, memberId = member.id))
            activityLogRepository.saveAndFlush(ActivityLog(type = ActivityType.THREAD_CREATED, memberId = member.id))

            // when
            val result = reportService.getActivity(adminPrincipal())

            // then
            assertThat(result.signupCount).isEqualTo(1)
            assertThat(result.loginCount).isEqualTo(2)
            assertThat(result.threadCreationCount).isEqualTo(1)
        }

        @Test
        @DisplayName("성공: 활동이 없으면 모두 0을 반환한다")
        fun noActivity() {
            // when
            val result = reportService.getActivity(adminPrincipal())

            // then
            assertThat(result.signupCount).isEqualTo(0)
            assertThat(result.loginCount).isEqualTo(0)
            assertThat(result.threadCreationCount).isEqualTo(0)
        }

        @Test
        @DisplayName("실패: 관리자가 아니면 FORBIDDEN 예외")
        fun forbiddenForMember() {
            // when & then
            assertThatThrownBy { reportService.getActivity(memberPrincipal()) }
                .isInstanceOf(ServiceException::class.java)
                .extracting("returnCode").isEqualTo(ReturnCode.FORBIDDEN)
        }
    }

    // =========================================================
    // generateReport
    // =========================================================
    @Nested
    inner class GenerateReport {

        @Test
        @DisplayName("성공: CSV 보고서에 헤더와 대화 데이터가 포함된다")
        fun success() {
            // given
            val member = memberRepository.saveAndFlush(
                Member(email = "user1@test.com", password = "encoded", name = "유저1")
            )
            val thread = threadRepository.saveAndFlush(Thread(memberId = member.id))

            // when
            val csv = reportService.generateReport(adminPrincipal())

            // then
            val lines = csv.lines().filter { it.isNotBlank() }
            assertThat(lines[0]).isEqualTo("thread_id,thread_created_at,member_id,member_email,member_name")
            assertThat(lines).hasSizeGreaterThanOrEqualTo(2)
            assertThat(lines[1]).contains(thread.id.toString())
            assertThat(lines[1]).contains("user1@test.com")
            assertThat(lines[1]).contains("유저1")
        }

        @Test
        @DisplayName("성공: 대화가 없으면 헤더만 포함된 CSV를 반환한다")
        fun emptyReport() {
            // when
            val csv = reportService.generateReport(adminPrincipal())

            // then
            val lines = csv.lines().filter { it.isNotBlank() }
            assertThat(lines).hasSize(1)
            assertThat(lines[0]).isEqualTo("thread_id,thread_created_at,member_id,member_email,member_name")
        }

        @Test
        @DisplayName("실패: 관리자가 아니면 FORBIDDEN 예외")
        fun forbiddenForMember() {
            // when & then
            assertThatThrownBy { reportService.generateReport(memberPrincipal()) }
                .isInstanceOf(ServiceException::class.java)
                .extracting("returnCode").isEqualTo(ReturnCode.FORBIDDEN)
        }
    }
}
