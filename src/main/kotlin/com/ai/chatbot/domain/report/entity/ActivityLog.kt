package com.ai.chatbot.domain.report.entity

import com.ai.chatbot.global.persistence.BaseEntity
import jakarta.persistence.*

@Entity
@Table(name = "activity_log")
class ActivityLog(

    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    val type: ActivityType,

    @Column(name = "member_id", nullable = false)
    val memberId: Long,
) : BaseEntity()
