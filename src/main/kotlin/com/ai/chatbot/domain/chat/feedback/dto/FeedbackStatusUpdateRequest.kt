package com.ai.chatbot.domain.chat.feedback.dto

import com.ai.chatbot.domain.chat.feedback.entity.FeedbackStatus
import jakarta.validation.constraints.NotNull

data class FeedbackStatusUpdateRequest(
    @field:NotNull(message = "상태는 필수입니다.")
    val status: FeedbackStatus,
)
