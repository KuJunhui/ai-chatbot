package com.ai.chatbot.domain.chat.feedback.dto

import com.ai.chatbot.domain.chat.feedback.entity.Feedback
import com.ai.chatbot.domain.chat.feedback.entity.FeedbackStatus
import java.time.Instant

data class FeedbackResponse(
    val id: Long,
    val memberId: Long,
    val threadId: Long,
    val isPositive: Boolean,
    val status: FeedbackStatus,
    val createdAt: Instant?,
) {
    companion object {
        fun from(feedback: Feedback) = FeedbackResponse(
            id = feedback.id,
            memberId = feedback.memberId,
            threadId = feedback.threadId,
            isPositive = feedback.isPositive,
            status = feedback.status,
            createdAt = feedback.createdAt,
        )
    }
}
