package com.ai.chatbot.domain.member.controller

import com.ai.chatbot.domain.member.dto.MemberCreateRequest
import com.ai.chatbot.domain.member.dto.MemberResponse
import com.ai.chatbot.domain.member.service.MemberService
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/member")
class MemberController(
    private val memberService: MemberService,
) {

    @PostMapping("/signup")
    fun signUp(
        @RequestBody @Valid request: MemberCreateRequest,
    ): ResponseEntity<MemberResponse> {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(memberService.signUp(request))
    }
}
