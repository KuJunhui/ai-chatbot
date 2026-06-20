package com.ai.chatbot.domain.member.serviceImpl

import com.ai.chatbot.domain.member.dto.MemberCreateRequest
import com.ai.chatbot.domain.member.dto.MemberResponse
import com.ai.chatbot.domain.member.entity.Member
import com.ai.chatbot.domain.member.repository.MemberRepository
import com.ai.chatbot.domain.member.service.MemberService
import com.ai.chatbot.domain.report.entity.ActivityLog
import com.ai.chatbot.domain.report.entity.ActivityType
import com.ai.chatbot.domain.report.repository.ActivityLogRepository
import com.ai.chatbot.global.exception.ReturnCode
import com.ai.chatbot.global.exception.ServiceException
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
@Transactional(readOnly = true)
class MemberServiceImpl(
    private val memberRepository: MemberRepository,
    private val passwordEncoder: PasswordEncoder,
    private val activityLogRepository: ActivityLogRepository,
) : MemberService {

    @Transactional
    override fun signUp(request: MemberCreateRequest): MemberResponse {
        if (memberRepository.existsByEmail(request.email)) {
            throw ServiceException(ReturnCode.EMAIL_ALREADY_EXISTS)
        }

        val member = Member(
            email = request.email,
            password = passwordEncoder.encode(request.password),
            name = request.name,
        )

        val saved = memberRepository.save(member)
        activityLogRepository.save(ActivityLog(type = ActivityType.SIGNUP, memberId = saved.id))
        return MemberResponse.from(saved)
    }
}
