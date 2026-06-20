package com.ai.chatbot.domain.report.serviceImpl

import com.ai.chatbot.domain.chat.thread.repository.ThreadRepository
import com.ai.chatbot.domain.member.repository.MemberRepository
import com.ai.chatbot.domain.report.dto.ActivityResponse
import com.ai.chatbot.domain.report.entity.ActivityType
import com.ai.chatbot.domain.report.repository.ActivityLogRepository
import com.ai.chatbot.domain.report.service.ReportService
import com.ai.chatbot.global.common.utils.RoleValidator
import com.ai.chatbot.global.security.MemberPrincipal
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Instant
import java.time.temporal.ChronoUnit

@Service
@Transactional(readOnly = true)
class ReportServiceImpl(
    private val activityLogRepository: ActivityLogRepository,
    private val threadRepository: ThreadRepository,
    private val memberRepository: MemberRepository,
    private val roleValidator: RoleValidator,
) : ReportService {

    override fun getActivity(principal: MemberPrincipal): ActivityResponse {
        roleValidator.validateAdminRole(principal)

        val since = Instant.now().minus(1, ChronoUnit.DAYS)

        val signupCount = activityLogRepository.countByTypeAndCreatedAtAfter(ActivityType.SIGNUP, since)
        val loginCount = activityLogRepository.countByTypeAndCreatedAtAfter(ActivityType.LOGIN, since)
        val threadCreationCount = activityLogRepository.countByTypeAndCreatedAtAfter(ActivityType.THREAD_CREATED, since)

        return ActivityResponse(
            signupCount = signupCount,
            loginCount = loginCount,
            threadCreationCount = threadCreationCount,
        )
    }

    override fun generateReport(principal: MemberPrincipal): String {
        roleValidator.validateAdminRole(principal)

        val since = Instant.now().minus(1, ChronoUnit.DAYS)
        val threads = threadRepository.findAllByCreatedAtAfterAndDeletedAtIsNull(since)

        val memberIds = threads.map { it.memberId }.distinct()
        val membersById = if (memberIds.isNotEmpty()) {
            memberRepository.findAllById(memberIds).associateBy { it.id }
        } else {
            emptyMap()
        }

        val sb = StringBuilder()
        sb.appendLine("thread_id,thread_created_at,member_id,member_email,member_name")

        for (thread in threads) {
            val member = membersById[thread.memberId]
            sb.appendLine(
                "${thread.id},${thread.createdAt},${member?.id ?: ""},${member?.email ?: ""},${member?.name ?: ""}"
            )
        }

        return sb.toString()
    }
}
