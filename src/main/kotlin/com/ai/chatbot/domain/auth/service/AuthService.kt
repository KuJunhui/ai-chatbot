package com.ai.chatbot.domain.auth.service

import com.ai.chatbot.domain.auth.dto.LoginRequest
import com.ai.chatbot.domain.auth.dto.LoginResponse

interface AuthService {

    fun login(request: LoginRequest): LoginResponse
}
