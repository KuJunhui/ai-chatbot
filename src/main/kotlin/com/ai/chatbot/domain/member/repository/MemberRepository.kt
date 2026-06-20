package com.ai.chatbot.domain.member.repository

import com.ai.chatbot.domain.member.entity.Member
import com.ai.chatbot.domain.member.entity.MemberRole
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.Optional

@Repository
interface MemberRepository : JpaRepository<Member, Long> {

    fun existsByEmail(email: String): Boolean

    fun existsByRole(role: MemberRole): Boolean

    fun findByEmail(email: String): Optional<Member>
}
