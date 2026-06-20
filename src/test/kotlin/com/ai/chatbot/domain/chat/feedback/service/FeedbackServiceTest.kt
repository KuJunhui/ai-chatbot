package com.ai.chatbot.domain.chat.feedback.service

import com.ai.chatbot.domain.chat.feedback.dto.FeedbackCreateRequest
import com.ai.chatbot.domain.chat.feedback.dto.FeedbackStatusUpdateRequest
import com.ai.chatbot.domain.chat.feedback.entity.Feedback
import com.ai.chatbot.domain.chat.feedback.entity.FeedbackStatus
import com.ai.chatbot.domain.chat.feedback.repository.FeedbackRepository
import com.ai.chatbot.domain.chat.feedback.serviceImpl.FeedbackServiceImpl
import com.ai.chatbot.domain.chat.thread.entity.Thread
import com.ai.chatbot.domain.chat.thread.repository.ThreadRepository
import com.ai.chatbot.domain.member.entity.MemberRole
import com.ai.chatbot.global.common.utils.RoleValidator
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
@Import(
    TestContainersConfig::class,
    FeedbackServiceImpl::class,
    RoleValidator::class,
    com.ai.chatbot.global.config.JpaConfig::class,
)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class FeedbackServiceTest {

    @Autowired
    lateinit var feedbackRepository: FeedbackRepository

    @Autowired
    lateinit var threadRepository: ThreadRepository

    @Autowired
    lateinit var feedbackService: FeedbackServiceImpl

    @AfterEach
    fun cleanup() {
        feedbackRepository.deleteAll()
        threadRepository.deleteAll()
    }

    private fun memberPrincipal(id: Long, role: MemberRole = MemberRole.MEMBER) =
        MemberPrincipal(
            id = id,
            email = "user$id@test.com",
            name = "유저$id",
            role = role,
            _password = "encoded",
        )

    private fun persistThread(memberId: Long): Thread {
        val thread = Thread(memberId = memberId)
        thread.addMember(memberId)
        return threadRepository.saveAndFlush(thread)
    }

    // =========================================================
    // 피드백 생성
    // =========================================================
    @Nested
    inner class CreateFeedback {

        @Test
        @DisplayName("성공: 일반 사용자가 자신의 대화에 피드백을 생성한다")
        fun success() {
            // given
            val principal = memberPrincipal(1L)
            val thread = persistThread(1L)
            val request = FeedbackCreateRequest(threadId = thread.id, isPositive = true)

            // when
            val result = feedbackService.createFeedback(principal, request)

            // then
            assertThat(result.id).isNotNull()
            assertThat(result.memberId).isEqualTo(1L)
            assertThat(result.threadId).isEqualTo(thread.id)
            assertThat(result.isPositive).isTrue()
            assertThat(result.status).isEqualTo(FeedbackStatus.PENDING)
            assertThat(result.createdAt).isNotNull()
        }

        @Test
        @DisplayName("성공: 관리자는 다른 사용자의 대화에도 피드백을 생성할 수 있다")
        fun adminCanCreateForAnyThread() {
            // given
            val admin = memberPrincipal(99L, MemberRole.ADMIN)
            val thread = persistThread(1L)
            val request = FeedbackCreateRequest(threadId = thread.id, isPositive = false)

            // when
            val result = feedbackService.createFeedback(admin, request)

            // then
            assertThat(result.memberId).isEqualTo(99L)
            assertThat(result.threadId).isEqualTo(thread.id)
            assertThat(result.isPositive).isFalse()
        }

        @Test
        @DisplayName("실패: 일반 사용자가 다른 사용자의 대화에 피드백을 생성하면 예외")
        fun memberCannotCreateForOthersThread() {
            // given
            val principal = memberPrincipal(2L)
            val thread = persistThread(1L)
            val request = FeedbackCreateRequest(threadId = thread.id, isPositive = true)

            // when & then
            assertThatThrownBy { feedbackService.createFeedback(principal, request) }
                .isInstanceOf(ServiceException::class.java)
                .extracting("returnCode").isEqualTo(ReturnCode.FORBIDDEN)
        }

        @Test
        @DisplayName("실패: 존재하지 않는 대화에 피드백을 생성하면 예외")
        fun threadNotFound() {
            // given
            val principal = memberPrincipal(1L)
            val request = FeedbackCreateRequest(threadId = 9999L, isPositive = true)

            // when & then
            assertThatThrownBy { feedbackService.createFeedback(principal, request) }
                .isInstanceOf(ServiceException::class.java)
                .extracting("returnCode").isEqualTo(ReturnCode.THREAD_NOT_FOUND)
        }

        @Test
        @DisplayName("실패: 같은 사용자가 같은 대화에 중복 피드백을 생성하면 예외")
        fun duplicateFeedback() {
            // given
            val principal = memberPrincipal(1L)
            val thread = persistThread(1L)
            val request = FeedbackCreateRequest(threadId = thread.id, isPositive = true)
            feedbackService.createFeedback(principal, request)

            // when & then
            assertThatThrownBy { feedbackService.createFeedback(principal, request) }
                .isInstanceOf(ServiceException::class.java)
                .extracting("returnCode").isEqualTo(ReturnCode.FEEDBACK_ALREADY_EXISTS)
        }

        @Test
        @DisplayName("성공: 서로 다른 사용자는 같은 대화에 각각 피드백을 생성할 수 있다")
        fun differentUsersCanCreateFeedbackOnSameThread() {
            // given
            val thread = persistThread(1L)
            val admin = memberPrincipal(99L, MemberRole.ADMIN)

            feedbackService.createFeedback(memberPrincipal(1L), FeedbackCreateRequest(threadId = thread.id, isPositive = true))

            // when
            val result = feedbackService.createFeedback(admin, FeedbackCreateRequest(threadId = thread.id, isPositive = false))

            // then
            assertThat(result.memberId).isEqualTo(99L)
            assertThat(feedbackRepository.count()).isEqualTo(2)
        }
    }

    // =========================================================
    // 피드백 목록 조회
    // =========================================================
    @Nested
    inner class GetFeedbacks {

        @Test
        @DisplayName("성공: 일반 사용자는 자신의 피드백만 조회한다")
        fun memberSeesOwnOnly() {
            // given
            val thread1 = persistThread(1L)
            val thread2 = persistThread(2L)
            feedbackRepository.saveAndFlush(Feedback(memberId = 1L, threadId = thread1.id, isPositive = true))
            feedbackRepository.saveAndFlush(Feedback(memberId = 2L, threadId = thread2.id, isPositive = false))

            val principal = memberPrincipal(1L)

            // when
            val result = feedbackService.getFeedbacks(principal, null, 20, "DESC", null)

            // then
            assertThat(result.content).hasSize(1)
            assertThat(result.content[0].memberId).isEqualTo(1L)
        }

        @Test
        @DisplayName("성공: 관리자는 모든 피드백을 조회한다")
        fun adminSeesAll() {
            // given
            val thread1 = persistThread(1L)
            val thread2 = persistThread(2L)
            feedbackRepository.saveAndFlush(Feedback(memberId = 1L, threadId = thread1.id, isPositive = true))
            feedbackRepository.saveAndFlush(Feedback(memberId = 2L, threadId = thread2.id, isPositive = false))

            val admin = memberPrincipal(99L, MemberRole.ADMIN)

            // when
            val result = feedbackService.getFeedbacks(admin, null, 20, "DESC", null)

            // then
            assertThat(result.content).hasSize(2)
        }

        @Test
        @DisplayName("성공: isPositive 필터링이 동작한다")
        fun filterByIsPositive() {
            // given
            val thread1 = persistThread(1L)
            val thread2 = persistThread(1L)
            feedbackRepository.saveAndFlush(Feedback(memberId = 1L, threadId = thread1.id, isPositive = true))
            feedbackRepository.saveAndFlush(Feedback(memberId = 1L, threadId = thread2.id, isPositive = false))

            val principal = memberPrincipal(1L)

            // when
            val result = feedbackService.getFeedbacks(principal, null, 20, "DESC", true)

            // then
            assertThat(result.content).hasSize(1)
            assertThat(result.content[0].isPositive).isTrue()
        }

        @Test
        @DisplayName("성공: 페이지네이션이 동작한다 - size보다 데이터가 많으면 hasNext=true")
        fun pagination_hasNext() {
            // given
            val principal = memberPrincipal(1L)
            repeat(3) {
                val thread = persistThread(1L)
                feedbackRepository.saveAndFlush(Feedback(memberId = 1L, threadId = thread.id, isPositive = true))
            }

            // when
            val firstPage = feedbackService.getFeedbacks(principal, null, 2, "ASC", null)

            // then
            assertThat(firstPage.content).hasSize(2)
            assertThat(firstPage.pageMeta.hasNext).isTrue()
            assertThat(firstPage.pageMeta.nextCursor).isNotNull()
        }

        @Test
        @DisplayName("성공: 페이지네이션이 동작한다 - size보다 데이터가 적으면 hasNext=false")
        fun pagination_noNext() {
            // given
            val principal = memberPrincipal(1L)
            val thread = persistThread(1L)
            feedbackRepository.saveAndFlush(Feedback(memberId = 1L, threadId = thread.id, isPositive = true))

            // when
            val result = feedbackService.getFeedbacks(principal, null, 20, "ASC", null)

            // then
            assertThat(result.content).hasSize(1)
            assertThat(result.pageMeta.hasNext).isFalse()
            assertThat(result.pageMeta.nextCursor).isNull()
        }

        @Test
        @DisplayName("성공: DESC 정렬 시 최신순으로 조회한다")
        fun sortDesc() {
            // given
            val principal = memberPrincipal(1L)
            val thread1 = persistThread(1L)
            val thread2 = persistThread(1L)
            val f1 = feedbackRepository.saveAndFlush(Feedback(memberId = 1L, threadId = thread1.id, isPositive = true))
            val f2 = feedbackRepository.saveAndFlush(Feedback(memberId = 1L, threadId = thread2.id, isPositive = false))

            // when
            val result = feedbackService.getFeedbacks(principal, null, 20, "DESC", null)

            // then
            assertThat(result.content[0].id).isEqualTo(f2.id)
            assertThat(result.content[1].id).isEqualTo(f1.id)
        }
    }

    // =========================================================
    // 피드백 상태 변경
    // =========================================================
    @Nested
    inner class UpdateFeedbackStatus {

        @Test
        @DisplayName("성공: 관리자가 피드백 상태를 변경한다")
        fun adminUpdatesStatus() {
            // given
            val thread = persistThread(1L)
            val feedback = feedbackRepository.saveAndFlush(Feedback(memberId = 1L, threadId = thread.id, isPositive = true))
            val admin = memberPrincipal(99L, MemberRole.ADMIN)
            val request = FeedbackStatusUpdateRequest(status = FeedbackStatus.RESOLVED)

            // when
            val result = feedbackService.updateFeedbackStatus(admin, feedback.id, request)

            // then
            assertThat(result.status).isEqualTo(FeedbackStatus.RESOLVED)
        }

        @Test
        @DisplayName("실패: 일반 사용자가 피드백 상태를 변경하면 예외")
        fun memberCannotUpdateStatus() {
            // given
            val thread = persistThread(1L)
            val feedback = feedbackRepository.saveAndFlush(Feedback(memberId = 1L, threadId = thread.id, isPositive = true))
            val principal = memberPrincipal(1L)
            val request = FeedbackStatusUpdateRequest(status = FeedbackStatus.RESOLVED)

            // when & then
            assertThatThrownBy { feedbackService.updateFeedbackStatus(principal, feedback.id, request) }
                .isInstanceOf(ServiceException::class.java)
                .extracting("returnCode").isEqualTo(ReturnCode.FORBIDDEN)
        }

        @Test
        @DisplayName("실패: 존재하지 않는 피드백 상태 변경 시 예외")
        fun feedbackNotFound() {
            // given
            val admin = memberPrincipal(99L, MemberRole.ADMIN)
            val request = FeedbackStatusUpdateRequest(status = FeedbackStatus.RESOLVED)

            // when & then
            assertThatThrownBy { feedbackService.updateFeedbackStatus(admin, 9999L, request) }
                .isInstanceOf(ServiceException::class.java)
                .extracting("returnCode").isEqualTo(ReturnCode.FEEDBACK_NOT_FOUND)
        }
    }
}
