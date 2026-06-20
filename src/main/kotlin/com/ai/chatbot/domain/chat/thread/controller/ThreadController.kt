package com.ai.chatbot.domain.chat.thread.controller

import com.ai.chatbot.domain.chat.thread.dto.ThreadResponse
import com.ai.chatbot.domain.chat.thread.entity.ThreadPage
import com.ai.chatbot.domain.chat.thread.service.ThreadService
import com.ai.chatbot.global.common.response.ApiResponse
import com.ai.chatbot.global.security.MemberPrincipal
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/thread")
class ThreadController(
    private val threadService: ThreadService,
) {

    @GetMapping
    fun getThreads(
        @AuthenticationPrincipal principal: MemberPrincipal,
        @ModelAttribute threadPage: ThreadPage,
    ): ResponseEntity<ApiResponse<List<ThreadResponse>>> {
        val pageResponse = threadService.getThreads(principal, threadPage.cursor, threadPage.size, threadPage.sort, threadPage.messageSize)
        return ResponseEntity.ok(ApiResponse.success(pageResponse))
    }

    @DeleteMapping("/{threadId}")
    fun deleteThread(
        @PathVariable threadId: Long,
        @AuthenticationPrincipal principal: MemberPrincipal,
    ): ResponseEntity<ApiResponse<Void>> {
        threadService.deleteThread(threadId, principal.id)
        return ResponseEntity.ok(ApiResponse.success())
    }
}
