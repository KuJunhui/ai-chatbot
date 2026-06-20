package com.ai.chatbot.domain.member.dto

import com.ai.chatbot.domain.member.entity.Member
import com.ai.chatbot.domain.member.entity.MemberRole
import java.time.Instant

data class MemberResponse(
    val id: Long,
    val email: String,
    val name: String,
    val role: MemberRole,
    val createdAt: Instant?,
) {
    companion object {
        fun from(member: Member) = MemberResponse(
            id = member.id,
            email = member.email,
            name = member.name,
            role = member.role,
            createdAt = member.createdAt,
        )
    }
}
