package com.ai.chatbot.domain.chat.feedback.dto

import jakarta.validation.constraints.NotNull

data class FeedbackCreateRequest(
    @field:NotNull(message = "대화 ID는 필수입니다.")
    val threadId: Long,

    @field:NotNull(message = "긍정/부정 여부는 필수입니다.")
    val isPositive: Boolean,
)
