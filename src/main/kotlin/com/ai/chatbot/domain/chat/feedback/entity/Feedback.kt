package com.ai.chatbot.domain.chat.feedback.entity

import com.ai.chatbot.global.persistence.BaseEntity
import jakarta.persistence.*

@Entity
@Table(
    name = "feedback",
    uniqueConstraints = [UniqueConstraint(columnNames = ["member_id", "thread_id"])]
)
class Feedback(

    @Column(name = "member_id", nullable = false)
    val memberId: Long,

    @Column(name = "thread_id", nullable = false)
    val threadId: Long,

    @Column(name = "is_positive", nullable = false)
    val isPositive: Boolean,

    @Enumerated(EnumType.STRING)
    @Column(length = 10, nullable = false)
    var status: FeedbackStatus = FeedbackStatus.PENDING,
) : BaseEntity() {

    fun updateStatus(status: FeedbackStatus) {
        this.status = status
    }
}
