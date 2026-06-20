package com.ai.chatbot.domain.member.dto

import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

data class MemberCreateRequest(
    @field:NotBlank(message = "이메일은 필수입니다.")
    @field:Email(message = "올바른 이메일 형식이 아닙니다.")
    val email: String,

    @field:NotBlank(message = "패스워드는 필수입니다.")
    @field:Size(min = 8, message = "패스워드는 최소 8자 이상이어야 합니다.")
    val password: String,

    @field:NotBlank(message = "이름은 필수입니다.")
    @field:Size(max = 20, message = "이름은 최대 20자까지 가능합니다.")
    val name: String,
)
