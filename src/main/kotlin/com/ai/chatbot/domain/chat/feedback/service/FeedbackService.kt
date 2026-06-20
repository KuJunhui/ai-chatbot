package com.ai.chatbot.domain.chat.feedback.service

import com.ai.chatbot.domain.chat.feedback.dto.FeedbackCreateRequest
import com.ai.chatbot.domain.chat.feedback.dto.FeedbackResponse
import com.ai.chatbot.domain.chat.feedback.dto.FeedbackStatusUpdateRequest
import com.ai.chatbot.global.common.response.PageResponse
import com.ai.chatbot.global.security.MemberPrincipal

interface FeedbackService {

    fun createFeedback(principal: MemberPrincipal, request: FeedbackCreateRequest): FeedbackResponse

    fun getFeedbacks(principal: MemberPrincipal, cursor: String?, size: Int, sort: String, isPositive: Boolean?): PageResponse<FeedbackResponse>

    fun updateFeedbackStatus(principal: MemberPrincipal, feedbackId: Long, request: FeedbackStatusUpdateRequest): FeedbackResponse
}
