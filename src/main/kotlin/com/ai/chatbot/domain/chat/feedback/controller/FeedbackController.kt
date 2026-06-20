package com.ai.chatbot.domain.chat.feedback.controller

import com.ai.chatbot.domain.chat.feedback.dto.FeedbackCreateRequest
import com.ai.chatbot.domain.chat.feedback.dto.FeedbackResponse
import com.ai.chatbot.domain.chat.feedback.dto.FeedbackStatusUpdateRequest
import com.ai.chatbot.domain.chat.feedback.entity.FeedbackPage
import com.ai.chatbot.domain.chat.feedback.service.FeedbackService
import com.ai.chatbot.global.common.response.ApiResponse
import com.ai.chatbot.global.security.MemberPrincipal
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/feedback")
class FeedbackController(
    private val feedbackService: FeedbackService,
) {

    @PostMapping
    fun createFeedback(
        @AuthenticationPrincipal principal: MemberPrincipal,
        @RequestBody @Valid request: FeedbackCreateRequest,
    ): ResponseEntity<ApiResponse<FeedbackResponse>> {
        val response = feedbackService.createFeedback(principal, request)
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.success(response))
    }

    @GetMapping
    fun getFeedbacks(
        @AuthenticationPrincipal principal: MemberPrincipal,
        @ModelAttribute feedbackPage: FeedbackPage,
    ): ResponseEntity<ApiResponse<List<FeedbackResponse>>> {
        val pageResponse = feedbackService.getFeedbacks(
            principal,
            feedbackPage.cursor,
            feedbackPage.size,
            feedbackPage.sort,
            feedbackPage.isPositive,
        )
        return ResponseEntity.ok(ApiResponse.success(pageResponse))
    }

    @PatchMapping("/{feedbackId}/status")
    fun updateFeedbackStatus(
        @AuthenticationPrincipal principal: MemberPrincipal,
        @PathVariable feedbackId: Long,
        @RequestBody @Valid request: FeedbackStatusUpdateRequest,
    ): ResponseEntity<ApiResponse<FeedbackResponse>> {
        val response = feedbackService.updateFeedbackStatus(principal, feedbackId, request)
        return ResponseEntity.ok(ApiResponse.success(response))
    }
}
