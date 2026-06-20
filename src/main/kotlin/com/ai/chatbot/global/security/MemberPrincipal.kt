package com.ai.chatbot.global.security

import com.ai.chatbot.domain.member.entity.Member
import com.ai.chatbot.domain.member.entity.MemberRole
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.userdetails.UserDetails

class MemberPrincipal(
    val id: Long,
    val email: String,
    val name: String,
    val role: MemberRole,
    private val _password: String,
) : UserDetails {

    override fun getAuthorities() = listOf(SimpleGrantedAuthority("ROLE_${role.name}"))
    override fun getPassword() = _password
    override fun getUsername() = email

    companion object {
        fun from(member: Member) = MemberPrincipal(
            id = member.id,
            email = member.email,
            name = member.name,
            role = member.role,
            _password = member.password,
        )
    }
}
