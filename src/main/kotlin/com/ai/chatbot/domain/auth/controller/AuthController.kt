package com.ai.chatbot.domain.auth.controller

import com.ai.chatbot.domain.auth.dto.LoginRequest
import com.ai.chatbot.domain.auth.dto.LoginResponse
import com.ai.chatbot.domain.auth.service.AuthService
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/v1/auth")
class AuthController(
    private val authService: AuthService,
) {

    @PostMapping("/login")
    fun login(
        @RequestBody @Valid request: LoginRequest,
    ): ResponseEntity<LoginResponse> {
        return ResponseEntity.ok(authService.login(request))
    }
}
