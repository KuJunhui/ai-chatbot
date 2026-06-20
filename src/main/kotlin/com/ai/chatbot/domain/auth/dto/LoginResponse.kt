package com.ai.chatbot.domain.auth.dto

data class LoginResponse(
    val accessToken: String,
    val refreshToken: String,
)
