package com.ai.chatbot.domain.member.service

import com.ai.chatbot.domain.member.dto.MemberCreateRequest
import com.ai.chatbot.domain.member.dto.MemberResponse

interface MemberService {

    fun signUp(request: MemberCreateRequest): MemberResponse
}
