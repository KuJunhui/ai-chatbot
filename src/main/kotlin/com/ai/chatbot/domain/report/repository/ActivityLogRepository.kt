package com.ai.chatbot.domain.report.repository

import com.ai.chatbot.domain.report.entity.ActivityLog
import com.ai.chatbot.domain.report.entity.ActivityType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.time.Instant

@Repository
interface ActivityLogRepository : JpaRepository<ActivityLog, Long> {

    fun countByTypeAndCreatedAtAfter(type: ActivityType, since: Instant): Long
}
