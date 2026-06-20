package com.ai.chatbot.global.config

import com.ai.chatbot.domain.member.entity.Member
import com.ai.chatbot.domain.member.entity.MemberRole
import com.ai.chatbot.domain.member.repository.MemberRepository
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Component

@Component
class AdminInitializer(
    private val memberRepository: MemberRepository,
    private val passwordEncoder: PasswordEncoder,
) : ApplicationRunner {

    override fun run(args: ApplicationArguments) {
        if (!memberRepository.existsByRole(MemberRole.ADMIN)) {
            memberRepository.save(
                Member(
                    email = "admin@example.com",
                    password = passwordEncoder.encode("admin1234"),
                    name = "관리자",
                    role = MemberRole.ADMIN,
                )
            )
        }
    }
}
