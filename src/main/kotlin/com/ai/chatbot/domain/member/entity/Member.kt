package com.ai.chatbot.domain.member.entity

import com.ai.chatbot.global.persistence.BaseEntity
import jakarta.persistence.*

@Entity
@Table(name = "member")
class Member(

    @Column(length = 50, nullable = false, unique = true)
    val email: String,

    @Column(length = 200, nullable = false)
    var password: String,

    @Column(length = 20, nullable = false)
    val name: String,

    @Enumerated(EnumType.STRING)
    @Column(length = 10, nullable = false)
    val role: MemberRole = MemberRole.MEMBER,
) : BaseEntity()
