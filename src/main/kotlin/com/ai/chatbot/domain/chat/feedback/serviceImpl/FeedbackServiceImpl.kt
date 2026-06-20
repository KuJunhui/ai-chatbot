package com.ai.chatbot.domain.chat.feedback.serviceImpl

import com.ai.chatbot.domain.chat.feedback.dto.FeedbackCreateRequest
import com.ai.chatbot.domain.chat.feedback.dto.FeedbackResponse
import com.ai.chatbot.domain.chat.feedback.dto.FeedbackStatusUpdateRequest
import com.ai.chatbot.domain.chat.feedback.entity.Feedback
import com.ai.chatbot.domain.chat.feedback.entity.FeedbackPage
import com.ai.chatbot.domain.chat.feedback.repository.FeedbackRepository
import com.ai.chatbot.domain.chat.feedback.service.FeedbackService
import com.ai.chatbot.domain.chat.thread.repository.ThreadRepository
import com.ai.chatbot.global.common.cursor.CursorUtils
import com.ai.chatbot.global.common.response.PageResponse
import com.ai.chatbot.global.common.utils.RoleValidator
import com.ai.chatbot.global.exception.ReturnCode
import com.ai.chatbot.global.exception.ServiceException
import com.ai.chatbot.global.security.MemberPrincipal
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class FeedbackServiceImpl(
    private val feedbackRepository: FeedbackRepository,
    private val threadRepository: ThreadRepository,
    private val roleValidator: RoleValidator,
) : FeedbackService {

    @Transactional
    override fun createFeedback(principal: MemberPrincipal, request: FeedbackCreateRequest): FeedbackResponse {
        val thread = threadRepository.findById(request.threadId)
            .filter { it.deletedAt == null }
            .orElseThrow { ServiceException(ReturnCode.THREAD_NOT_FOUND) }

        if (!roleValidator.isAdmin(principal) && thread.memberId != principal.id) {
            throw ServiceException(ReturnCode.FORBIDDEN)
        }

        if (feedbackRepository.existsByMemberIdAndThreadId(principal.id, request.threadId)) {
            throw ServiceException(ReturnCode.FEEDBACK_ALREADY_EXISTS)
        }

        val feedback = Feedback(
            memberId = principal.id,
            threadId = request.threadId,
            isPositive = request.isPositive,
        )

        return FeedbackResponse.from(feedbackRepository.save(feedback))
    }

    override fun getFeedbacks(
        principal: MemberPrincipal,
        cursor: String?,
        size: Int,
        sort: String,
        isPositive: Boolean?,
    ): PageResponse<FeedbackResponse> {
        val pageSize = size.coerceAtMost(FeedbackPage.MAX_PAGE_SIZE)
        val pageable = PageRequest.of(0, pageSize + 1)
        val isDesc = sort.equals("DESC", ignoreCase = true)
        val isAdmin = roleValidator.isAdmin(principal)

        val feedbacks = if (isAdmin) {
            fetchAllFeedbacks(cursor, pageable, isDesc, isPositive)
        } else {
            fetchFeedbacksByMember(principal.id, cursor, pageable, isDesc, isPositive)
        }

        val hasNext = feedbacks.size > pageSize
        val content = if (hasNext) feedbacks.subList(0, pageSize) else feedbacks

        val responses = content.map { FeedbackResponse.from(it) }

        val nextCursor = if (hasNext) {
            val last = content.last()
            CursorUtils.encode(last.createdAt!!, last.id)
        } else {
            null
        }

        return PageResponse.of(responses, pageSize, hasNext, nextCursor)
    }

    @Transactional
    override fun updateFeedbackStatus(
        principal: MemberPrincipal,
        feedbackId: Long,
        request: FeedbackStatusUpdateRequest,
    ): FeedbackResponse {
        roleValidator.validateAdminRole(principal)

        val feedback = feedbackRepository.findById(feedbackId)
            .filter { it.deletedAt == null }
            .orElseThrow { ServiceException(ReturnCode.FEEDBACK_NOT_FOUND) }

        feedback.updateStatus(request.status)

        return FeedbackResponse.from(feedback)
    }

    private fun fetchFeedbacksByMember(
        memberId: Long,
        cursor: String?,
        pageable: PageRequest,
        isDesc: Boolean,
        isPositive: Boolean?,
    ): List<Feedback> {
        if (isPositive != null) {
            return fetchFeedbacksByMemberWithFilter(memberId, cursor, pageable, isDesc, isPositive)
        }
        if (cursor == null) {
            return if (isDesc) feedbackRepository.findByMemberIdDesc(memberId, pageable)
            else feedbackRepository.findByMemberIdAsc(memberId, pageable)
        }
        val cursorData = CursorUtils.decode(cursor)
        return if (isDesc) {
            feedbackRepository.findByMemberIdWithCursorDesc(memberId, cursorData.createdAt, cursorData.idAsLong(), pageable)
        } else {
            feedbackRepository.findByMemberIdWithCursorAsc(memberId, cursorData.createdAt, cursorData.idAsLong(), pageable)
        }
    }

    private fun fetchFeedbacksByMemberWithFilter(
        memberId: Long,
        cursor: String?,
        pageable: PageRequest,
        isDesc: Boolean,
        isPositive: Boolean,
    ): List<Feedback> {
        if (cursor == null) {
            return if (isDesc) feedbackRepository.findByMemberIdAndIsPositiveDesc(memberId, isPositive, pageable)
            else feedbackRepository.findByMemberIdAndIsPositiveAsc(memberId, isPositive, pageable)
        }
        val cursorData = CursorUtils.decode(cursor)
        return if (isDesc) {
            feedbackRepository.findByMemberIdAndIsPositiveWithCursorDesc(memberId, isPositive, cursorData.createdAt, cursorData.idAsLong(), pageable)
        } else {
            feedbackRepository.findByMemberIdAndIsPositiveWithCursorAsc(memberId, isPositive, cursorData.createdAt, cursorData.idAsLong(), pageable)
        }
    }

    private fun fetchAllFeedbacks(
        cursor: String?,
        pageable: PageRequest,
        isDesc: Boolean,
        isPositive: Boolean?,
    ): List<Feedback> {
        if (isPositive != null) {
            return fetchAllFeedbacksWithFilter(cursor, pageable, isDesc, isPositive)
        }
        if (cursor == null) {
            return if (isDesc) feedbackRepository.findAllDesc(pageable)
            else feedbackRepository.findAllAsc(pageable)
        }
        val cursorData = CursorUtils.decode(cursor)
        return if (isDesc) {
            feedbackRepository.findAllWithCursorDesc(cursorData.createdAt, cursorData.idAsLong(), pageable)
        } else {
            feedbackRepository.findAllWithCursorAsc(cursorData.createdAt, cursorData.idAsLong(), pageable)
        }
    }

    private fun fetchAllFeedbacksWithFilter(
        cursor: String?,
        pageable: PageRequest,
        isDesc: Boolean,
        isPositive: Boolean,
    ): List<Feedback> {
        if (cursor == null) {
            return if (isDesc) feedbackRepository.findAllByIsPositiveDesc(isPositive, pageable)
            else feedbackRepository.findAllByIsPositiveAsc(isPositive, pageable)
        }
        val cursorData = CursorUtils.decode(cursor)
        return if (isDesc) {
            feedbackRepository.findAllByIsPositiveWithCursorDesc(isPositive, cursorData.createdAt, cursorData.idAsLong(), pageable)
        } else {
            feedbackRepository.findAllByIsPositiveWithCursorAsc(isPositive, cursorData.createdAt, cursorData.idAsLong(), pageable)
        }
    }
}
