package com.ai.chatbot.domain.chat.thread.service

import com.ai.chatbot.domain.chat.chatmessage.entity.AuthorType
import com.ai.chatbot.domain.chat.chatmessage.entity.ChatMessage
import com.ai.chatbot.domain.chat.chatmessage.repository.ChatMessageRepository
import com.ai.chatbot.domain.chat.thread.entity.Thread
import com.ai.chatbot.domain.chat.thread.repository.ThreadMemberRepository
import com.ai.chatbot.domain.chat.thread.repository.ThreadRepository
import com.ai.chatbot.domain.chat.thread.serviceImpl.ThreadServiceImpl
import com.ai.chatbot.domain.member.entity.Member
import com.ai.chatbot.domain.member.entity.MemberRole
import com.ai.chatbot.domain.member.repository.MemberRepository
import com.ai.chatbot.global.common.utils.RoleValidator
import com.ai.chatbot.global.config.JpaConfig
import com.ai.chatbot.global.exception.ReturnCode
import com.ai.chatbot.global.exception.ServiceException
import com.ai.chatbot.global.security.MemberPrincipal
import com.ai.chatbot.support.TestContainersConfig
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import java.time.Instant
import java.time.temporal.ChronoUnit

@DataJpaTest
@ActiveProfiles("test")
@Import(
    TestContainersConfig::class,
    ThreadServiceImpl::class,
    RoleValidator::class,
    JpaConfig::class,
)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ThreadServiceTest {

    @Autowired
    lateinit var threadService: ThreadServiceImpl

    @Autowired
    lateinit var threadRepository: ThreadRepository

    @Autowired
    lateinit var threadMemberRepository: ThreadMemberRepository

    @Autowired
    lateinit var chatMessageRepository: ChatMessageRepository

    @Autowired
    lateinit var memberRepository: MemberRepository

    private lateinit var memberUser: Member
    private lateinit var memberUser2: Member
    private lateinit var memberAdmin: Member

    @BeforeEach
    fun setUp() {
        memberUser = memberRepository.saveAndFlush(
            Member(email = "user@test.com", password = "encoded", name = "유저1", role = MemberRole.MEMBER)
        )
        memberUser2 = memberRepository.saveAndFlush(
            Member(email = "user2@test.com", password = "encoded", name = "유저2", role = MemberRole.MEMBER)
        )
        memberAdmin = memberRepository.saveAndFlush(
            Member(email = "admin@test.com", password = "encoded", name = "관리자", role = MemberRole.ADMIN)
        )
    }

    @AfterEach
    fun cleanup() {
        chatMessageRepository.deleteAll()
        threadMemberRepository.deleteAll()
        threadRepository.deleteAll()
        memberRepository.deleteAll()
    }

    // =========================================================
    // Helper
    // =========================================================
    private fun createThread(memberId: Long, lastMessageAt: Instant? = null): Thread {
        val thread = Thread(memberId = memberId, lastMessageAt = lastMessageAt)
        thread.addMember(memberId)
        return threadRepository.saveAndFlush(thread)
    }

    private fun principalOf(member: Member): MemberPrincipal =
        MemberPrincipal(id = member.id, email = member.email, name = member.name, role = member.role, _password = member.password)

    // =========================================================
    // getOrCreateThread
    // =========================================================
    @Nested
    @DisplayName("getOrCreateThread")
    inner class GetOrCreateThread {

        @Test
        @DisplayName("첫 질문 시 새 스레드를 생성한다")
        fun firstQuestion_createsNewThread() {
            val thread = threadService.getOrCreateThread(memberUser.id)

            assertThat(thread.id).isNotEqualTo(0L)
            assertThat(thread.memberId).isEqualTo(memberUser.id)
            assertThat(thread.members).hasSize(1)
            assertThat(thread.members[0].memberId).isEqualTo(memberUser.id)
        }

        @Test
        @DisplayName("마지막 질문 후 30분 이내에 질문하면 기존 스레드를 재사용한다")
        fun within30Min_reusesThread() {
            val existing = createThread(memberUser.id, Instant.now().minus(10, ChronoUnit.MINUTES))

            val result = threadService.getOrCreateThread(memberUser.id)

            assertThat(result.id).isEqualTo(existing.id)
        }

        @Test
        @DisplayName("마지막 질문 후 정확히 30분이 지난 시점에 질문하면 새 스레드를 생성한다")
        fun exactly30Min_createsNewThread() {
            createThread(memberUser.id, Instant.now().minus(30, ChronoUnit.MINUTES))

            val result = threadService.getOrCreateThread(memberUser.id)

            assertThat(result.id).isNotEqualTo(0L)
            val allThreads = threadRepository.findAllByMemberId(memberUser.id)
            assertThat(allThreads).hasSizeGreaterThanOrEqualTo(2)
        }

        @Test
        @DisplayName("마지막 질문 후 30분이 초과된 시점에 질문하면 새 스레드를 생성한다")
        fun after30Min_createsNewThread() {
            val old = createThread(memberUser.id, Instant.now().minus(31, ChronoUnit.MINUTES))

            val result = threadService.getOrCreateThread(memberUser.id)

            assertThat(result.id).isNotEqualTo(old.id)
        }

        @Test
        @DisplayName("lastMessageAt이 null인 스레드가 있으면 새 스레드를 생성한다")
        fun nullLastMessageAt_createsNewThread() {
            val existing = createThread(memberUser.id, null)

            val result = threadService.getOrCreateThread(memberUser.id)

            assertThat(result.id).isNotEqualTo(existing.id)
        }

        @Test
        @DisplayName("다른 유저의 스레드에는 영향을 받지 않는다")
        fun differentUser_independentThreads() {
            createThread(memberUser2.id, Instant.now().minus(5, ChronoUnit.MINUTES))

            val result = threadService.getOrCreateThread(memberUser.id)

            assertThat(result.memberId).isEqualTo(memberUser.id)
            val user1Threads = threadRepository.findAllByMemberId(memberUser.id)
            assertThat(user1Threads).hasSize(1)
        }

        @Test
        @DisplayName("연속으로 호출해도 30분 이내면 같은 스레드를 반환한다")
        fun multipleCallsWithin30Min_sameThread() {
            val first = threadService.getOrCreateThread(memberUser.id)
            first.updateLastMessageAt(Instant.now())
            threadRepository.saveAndFlush(first)

            val second = threadService.getOrCreateThread(memberUser.id)

            assertThat(first.id).isEqualTo(second.id)
        }
    }

    // =========================================================
    // deleteThread
    // =========================================================
    @Nested
    @DisplayName("deleteThread")
    inner class DeleteThread {

        @Test
        @DisplayName("자신의 스레드를 삭제할 수 있다")
        fun ownerCanDelete() {
            val thread = createThread(memberUser.id, Instant.now())

            threadService.deleteThread(thread.id, memberUser.id)

            val deleted = threadRepository.findById(thread.id).orElseThrow()
            assertThat(deleted.deletedAt).isNotNull()
        }

        @Test
        @DisplayName("다른 유저의 스레드는 삭제할 수 없다 (FORBIDDEN)")
        fun nonOwnerCannotDelete() {
            val thread = createThread(memberUser.id, Instant.now())

            assertThatThrownBy { threadService.deleteThread(thread.id, memberUser2.id) }
                .isInstanceOf(ServiceException::class.java)
                .extracting("returnCode").isEqualTo(ReturnCode.FORBIDDEN)
        }

        @Test
        @DisplayName("존재하지 않는 스레드 삭제 시 THREAD_NOT_FOUND")
        fun deleteNonExistent_notFound() {
            assertThatThrownBy { threadService.deleteThread(99999L, memberUser.id) }
                .isInstanceOf(ServiceException::class.java)
                .extracting("returnCode").isEqualTo(ReturnCode.THREAD_NOT_FOUND)
        }

        @Test
        @DisplayName("이미 삭제된 스레드 삭제 시 THREAD_NOT_FOUND")
        fun deleteAlreadyDeleted_notFound() {
            val thread = createThread(memberUser.id, Instant.now())
            threadService.deleteThread(thread.id, memberUser.id)

            assertThatThrownBy { threadService.deleteThread(thread.id, memberUser.id) }
                .isInstanceOf(ServiceException::class.java)
                .extracting("returnCode").isEqualTo(ReturnCode.THREAD_NOT_FOUND)
        }
    }

    // =========================================================
    // getThreads
    // =========================================================
    @Nested
    @DisplayName("getThreads")
    inner class GetThreads {

        @Test
        @DisplayName("일반 유저는 자신의 스레드만 조회할 수 있다")
        fun memberSeesOnlyOwnThreads() {
            createThread(memberUser.id, Instant.now())
            createThread(memberUser.id, Instant.now().minus(1, ChronoUnit.HOURS))
            createThread(memberUser2.id, Instant.now())

            val result = threadService.getThreads(principalOf(memberUser), null, 10, "DESC", 20)

            assertThat(result.content).hasSize(2)
        }

        @Test
        @DisplayName("관리자는 모든 유저의 스레드를 조회할 수 있다")
        fun adminSeesAllThreads() {
            createThread(memberUser.id, Instant.now())
            createThread(memberUser2.id, Instant.now())

            val result = threadService.getThreads(principalOf(memberAdmin), null, 10, "DESC", 20)

            assertThat(result.content).hasSize(2)
        }

        @Test
        @DisplayName("DESC 정렬: 최신 스레드가 먼저 나온다")
        fun descSort_newestFirst() {
            val older = createThread(memberUser.id, Instant.now().minus(2, ChronoUnit.HOURS))
            val newer = createThread(memberUser.id, Instant.now())

            val result = threadService.getThreads(principalOf(memberUser), null, 10, "DESC", 20)

            assertThat(result.content).hasSize(2)
            assertThat(result.content[0].id).isEqualTo(newer.id)
            assertThat(result.content[1].id).isEqualTo(older.id)
        }

        @Test
        @DisplayName("ASC 정렬: 오래된 스레드가 먼저 나온다")
        fun ascSort_oldestFirst() {
            val older = createThread(memberUser.id, Instant.now().minus(2, ChronoUnit.HOURS))
            val newer = createThread(memberUser.id, Instant.now())

            val result = threadService.getThreads(principalOf(memberUser), null, 10, "ASC", 20)

            assertThat(result.content).hasSize(2)
            assertThat(result.content[0].id).isEqualTo(older.id)
            assertThat(result.content[1].id).isEqualTo(newer.id)
        }

        @Test
        @DisplayName("페이지네이션: hasNext가 true이면 nextCursor가 존재한다")
        fun pagination_hasNext() {
            repeat(3) {
                createThread(memberUser.id, Instant.now().minus(it.toLong(), ChronoUnit.HOURS))
            }

            val result = threadService.getThreads(principalOf(memberUser), null, 2, "DESC", 20)

            assertThat(result.content).hasSize(2)
            assertThat(result.pageMeta.hasNext).isTrue()
            assertThat(result.pageMeta.nextCursor).isNotNull()
        }

        @Test
        @DisplayName("페이지네이션: cursor를 사용하여 다음 페이지를 조회할 수 있다")
        fun pagination_cursorNavigation() {
            repeat(5) {
                createThread(memberUser.id, Instant.now().minus(it.toLong(), ChronoUnit.HOURS))
            }

            val firstPage = threadService.getThreads(principalOf(memberUser), null, 2, "DESC", 20)
            assertThat(firstPage.content).hasSize(2)
            assertThat(firstPage.pageMeta.hasNext).isTrue()

            val secondPage = threadService.getThreads(principalOf(memberUser), firstPage.pageMeta.nextCursor, 2, "DESC", 20)
            assertThat(secondPage.content).hasSize(2)
            assertThat(secondPage.pageMeta.hasNext).isTrue()

            val firstIds = firstPage.content.map { it.id }.toSet()
            val secondIds = secondPage.content.map { it.id }.toSet()
            assertThat(firstIds.intersect(secondIds)).isEmpty()
        }

        @Test
        @DisplayName("마지막 페이지에서는 hasNext가 false이다")
        fun pagination_lastPage_hasNextFalse() {
            createThread(memberUser.id, Instant.now())

            val result = threadService.getThreads(principalOf(memberUser), null, 10, "DESC", 20)

            assertThat(result.pageMeta.hasNext).isFalse()
            assertThat(result.pageMeta.nextCursor).isNull()
        }

        @Test
        @DisplayName("스레드가 없으면 빈 리스트를 반환한다")
        fun noThreads_emptyList() {
            val result = threadService.getThreads(principalOf(memberUser), null, 10, "DESC", 20)

            assertThat(result.content).isEmpty()
            assertThat(result.pageMeta.hasNext).isFalse()
        }

        @Test
        @DisplayName("스레드별 메시지가 포함되어 응답된다")
        fun threadsContainMessages() {
            val thread = createThread(memberUser.id, Instant.now())
            chatMessageRepository.saveAndFlush(ChatMessage.ofUser(thread.id, memberUser.id, "안녕하세요"))
            chatMessageRepository.saveAndFlush(ChatMessage.ofBot(thread.id, "안녕하세요! 무엇을 도와드릴까요?"))

            val result = threadService.getThreads(principalOf(memberUser), null, 10, "DESC", 20)

            assertThat(result.content).hasSize(1)
            assertThat(result.content[0].messages).hasSize(2)
            assertThat(result.content[0].messages[0].authorType).isEqualTo(AuthorType.USER)
            assertThat(result.content[0].messages[1].authorType).isEqualTo(AuthorType.BOT)
        }

        @Test
        @DisplayName("messageSize 파라미터로 스레드당 메시지 수를 제한할 수 있다")
        fun messageSizeLimitsMessages() {
            val thread = createThread(memberUser.id, Instant.now())
            repeat(10) { i ->
                chatMessageRepository.saveAndFlush(ChatMessage.ofUser(thread.id, memberUser.id, "질문 $i"))
            }

            val result = threadService.getThreads(principalOf(memberUser), null, 10, "DESC", 3)

            assertThat(result.content[0].messages).hasSize(3)
        }

        @Test
        @DisplayName("삭제된 스레드는 조회되지 않는다")
        fun deletedThreadsNotShown() {
            val thread = createThread(memberUser.id, Instant.now())
            threadService.deleteThread(thread.id, memberUser.id)

            val result = threadService.getThreads(principalOf(memberUser), null, 10, "DESC", 20)

            assertThat(result.content).isEmpty()
        }

        @Test
        @DisplayName("size가 MAX_PAGE_SIZE를 초과하면 MAX_PAGE_SIZE로 제한된다")
        fun sizeExceedsMax_clamped() {
            repeat(20) {
                createThread(memberUser.id, Instant.now().minus(it.toLong(), ChronoUnit.HOURS))
            }

            val result = threadService.getThreads(principalOf(memberUser), null, 100, "DESC", 20)

            assertThat(result.content.size).isLessThanOrEqualTo(15)
        }

        @Test
        @DisplayName("관리자의 cursor 기반 페이지네이션도 동작한다")
        fun adminCursorPagination() {
            repeat(5) {
                createThread(memberUser.id, Instant.now().minus(it.toLong(), ChronoUnit.HOURS))
            }

            val firstPage = threadService.getThreads(principalOf(memberAdmin), null, 2, "DESC", 20)
            assertThat(firstPage.content).hasSize(2)
            assertThat(firstPage.pageMeta.hasNext).isTrue()

            val secondPage = threadService.getThreads(principalOf(memberAdmin), firstPage.pageMeta.nextCursor, 2, "DESC", 20)
            assertThat(secondPage.content).hasSize(2)

            val firstIds = firstPage.content.map { it.id }.toSet()
            val secondIds = secondPage.content.map { it.id }.toSet()
            assertThat(firstIds.intersect(secondIds)).isEmpty()
        }
    }

    // =========================================================
    // findById
    // =========================================================
    @Nested
    @DisplayName("findById")
    inner class FindById {

        @Test
        @DisplayName("존재하는 스레드를 조회할 수 있다")
        fun existingThread_success() {
            val thread = createThread(memberUser.id, Instant.now())

            val result = threadService.findById(thread.id)

            assertThat(result.id).isEqualTo(thread.id)
        }

        @Test
        @DisplayName("존재하지 않는 스레드 조회 시 THREAD_NOT_FOUND")
        fun nonExistent_notFound() {
            assertThatThrownBy { threadService.findById(99999L) }
                .isInstanceOf(ServiceException::class.java)
                .extracting("returnCode").isEqualTo(ReturnCode.THREAD_NOT_FOUND)
        }

        @Test
        @DisplayName("소프트 삭제된 스레드 조회 시 THREAD_NOT_FOUND")
        fun softDeleted_notFound() {
            val thread = createThread(memberUser.id, Instant.now())
            threadService.deleteThread(thread.id, memberUser.id)

            assertThatThrownBy { threadService.findById(thread.id) }
                .isInstanceOf(ServiceException::class.java)
                .extracting("returnCode").isEqualTo(ReturnCode.THREAD_NOT_FOUND)
        }
    }

    // =========================================================
    // validateMembership
    // =========================================================
    @Nested
    @DisplayName("validateMembership")
    inner class ValidateMembership {

        @Test
        @DisplayName("스레드 멤버인 경우 검증 성공")
        fun validMember_success() {
            val thread = createThread(memberUser.id, Instant.now())

            threadService.validateMembership(thread.id, memberUser.id)
        }

        @Test
        @DisplayName("스레드 멤버가 아닌 경우 THREAD_NOT_MEMBER")
        fun nonMember_throwsException() {
            val thread = createThread(memberUser.id, Instant.now())

            assertThatThrownBy { threadService.validateMembership(thread.id, memberUser2.id) }
                .isInstanceOf(ServiceException::class.java)
                .extracting("returnCode").isEqualTo(ReturnCode.THREAD_NOT_MEMBER)
        }
    }

    // =========================================================
    // updateLastMessageAt
    // =========================================================
    @Nested
    @DisplayName("updateLastMessageAt")
    inner class UpdateLastMessageAt {

        @Test
        @DisplayName("스레드의 lastMessageAt을 현재 시간으로 업데이트한다")
        fun updatesTimestamp() {
            val thread = createThread(memberUser.id, null)
            assertThat(thread.lastMessageAt).isNull()

            threadService.updateLastMessageAt(thread.id)

            val updated = threadRepository.findById(thread.id).orElseThrow()
            assertThat(updated.lastMessageAt).isNotNull()
        }

        @Test
        @DisplayName("존재하지 않는 스레드에 대해 호출 시 THREAD_NOT_FOUND")
        fun nonExistentThread_notFound() {
            assertThatThrownBy { threadService.updateLastMessageAt(99999L) }
                .isInstanceOf(ServiceException::class.java)
                .extracting("returnCode").isEqualTo(ReturnCode.THREAD_NOT_FOUND)
        }
    }
}
