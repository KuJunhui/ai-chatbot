package com.ai.chatbot.domain.chat.thread.serviceImpl

import com.ai.chatbot.domain.chat.chatmessage.dto.ChatMessageResponse
import com.ai.chatbot.domain.chat.chatmessage.repository.ChatMessageRepository
import com.ai.chatbot.domain.chat.thread.dto.ThreadResponse
import com.ai.chatbot.domain.chat.thread.entity.Thread
import com.ai.chatbot.domain.chat.thread.entity.ThreadPage
import com.ai.chatbot.domain.chat.thread.repository.ThreadMemberRepository
import com.ai.chatbot.domain.chat.thread.repository.ThreadRepository
import com.ai.chatbot.domain.chat.thread.service.ThreadService
import com.ai.chatbot.domain.report.entity.ActivityLog
import com.ai.chatbot.domain.report.entity.ActivityType
import com.ai.chatbot.domain.report.repository.ActivityLogRepository
import com.ai.chatbot.global.common.cursor.CursorUtils
import com.ai.chatbot.global.common.response.PageResponse
import com.ai.chatbot.global.common.utils.RoleValidator
import com.ai.chatbot.global.exception.ReturnCode
import com.ai.chatbot.global.exception.ServiceException
import com.ai.chatbot.global.security.MemberPrincipal
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant

@Service
@Transactional(readOnly = true)
class ThreadServiceImpl(
    private val threadRepository: ThreadRepository,
    private val threadMemberRepository: ThreadMemberRepository,
    private val chatMessageRepository: ChatMessageRepository,
    private val roleValidator: RoleValidator,
    private val activityLogRepository: ActivityLogRepository,
) : ThreadService {

    companion object {
        private val THREAD_TIMEOUT = Duration.ofMinutes(30)
    }

    override fun getThreads(principal: MemberPrincipal, cursor: String?, size: Int, sort: String, messageSize: Int): PageResponse<ThreadResponse> {
        val pageSize = size.coerceAtMost(ThreadPage.MAX_PAGE_SIZE)
        val msgSize = messageSize.coerceAtMost(ThreadPage.MAX_MESSAGE_SIZE)
        val pageable = PageRequest.of(0, pageSize + 1)
        val isDesc = sort.equals("DESC", ignoreCase = true)
        val isAdmin = roleValidator.isAdmin(principal)

        val threads = if (isAdmin) {
            fetchAllThreads(cursor, pageable, isDesc)
        } else {
            fetchThreadsByMember(principal.id, cursor, pageable, isDesc)
        }

        val hasNext = threads.size > pageSize
        val content = if (hasNext) threads.subList(0, pageSize) else threads

        // 메시지 배치 조회 (N+1 방지) → 스레드당 최근 N개만 반환
        val threadIds = content.map { it.id }
        val messagesByThreadId = if (threadIds.isNotEmpty()) {
            chatMessageRepository.findByThreadIdInAndDeletedAtIsNullOrderByCreatedAtAsc(threadIds)
                .groupBy { it.threadId }
                .mapValues { (_, messages) -> messages.takeLast(msgSize) }
        } else {
            emptyMap()
        }

        val responses = content.map { thread ->
            val messages = messagesByThreadId[thread.id]
                ?.map { ChatMessageResponse.from(it) }
                ?: emptyList()
            ThreadResponse.from(thread, messages)
        }

        val nextCursor = if (hasNext) {
            val last = content.last()
            CursorUtils.encode(last.createdAt!!, last.id)
        } else {
            null
        }

        return PageResponse.of(responses, pageSize, hasNext, nextCursor)
    }

    private fun fetchThreadsByMember(memberId: Long, cursor: String?, pageable: PageRequest, isDesc: Boolean): List<Thread> {
        if (cursor == null) {
            return if (isDesc) threadRepository.findByMemberIdDesc(memberId, pageable)
            else threadRepository.findByMemberIdAsc(memberId, pageable)
        }
        val cursorData = CursorUtils.decode(cursor)
        return if (isDesc) {
            threadRepository.findByMemberIdWithCursorDesc(memberId, cursorData.createdAt, cursorData.idAsLong(), pageable)
        } else {
            threadRepository.findByMemberIdWithCursorAsc(memberId, cursorData.createdAt, cursorData.idAsLong(), pageable)
        }
    }

    private fun fetchAllThreads(cursor: String?, pageable: PageRequest, isDesc: Boolean): List<Thread> {
        if (cursor == null) {
            return if (isDesc) threadRepository.findAllDesc(pageable)
            else threadRepository.findAllAsc(pageable)
        }
        val cursorData = CursorUtils.decode(cursor)
        return if (isDesc) {
            threadRepository.findAllWithCursorDesc(cursorData.createdAt, cursorData.idAsLong(), pageable)
        } else {
            threadRepository.findAllWithCursorAsc(cursorData.createdAt, cursorData.idAsLong(), pageable)
        }
    }

    @Transactional
    override fun getOrCreateThread(memberId: Long): Thread {
        val latestThread = threadRepository.findLatestByMemberId(memberId, PageRequest.of(0, 1))
            .firstOrNull()

        if (latestThread?.lastMessageAt != null) {
            val cutoff = Instant.now().minus(THREAD_TIMEOUT)
            if (latestThread.lastMessageAt!!.isAfter(cutoff)) {
                return latestThread
            }
        }

        val newThread = Thread(memberId = memberId)
        newThread.addMember(memberId)
        val saved = threadRepository.save(newThread)
        activityLogRepository.save(ActivityLog(type = ActivityType.THREAD_CREATED, memberId = memberId))
        return saved
    }

    @Transactional
    override fun deleteThread(threadId: Long, memberId: Long) {
        val thread = findById(threadId)
        if (thread.memberId != memberId) {
            throw ServiceException(ReturnCode.FORBIDDEN)
        }
        thread.softDelete()
    }

    override fun validateMembership(threadId: Long, memberId: Long) {
        threadMemberRepository.findByThreadIdAndMemberIdAndDeletedAtIsNull(threadId, memberId)
            ?: throw ServiceException(ReturnCode.THREAD_NOT_MEMBER)
    }

    override fun findById(threadId: Long): Thread {
        return threadRepository.findById(threadId)
            .filter { it.deletedAt == null }
            .orElseThrow { ServiceException(ReturnCode.THREAD_NOT_FOUND) }
    }

    @Transactional
    override fun updateLastMessageAt(threadId: Long) {
        val thread = findById(threadId)
        thread.updateLastMessageAt(Instant.now())
    }
}
