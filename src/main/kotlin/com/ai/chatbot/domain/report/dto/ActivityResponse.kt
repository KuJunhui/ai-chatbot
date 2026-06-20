package com.ai.chatbot.domain.report.dto

data class ActivityResponse(
    val signupCount: Long,
    val loginCount: Long,
    val threadCreationCount: Long,
)
