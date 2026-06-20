package com.ai.chatbot.domain.auth.service

import java.time.Duration

interface RefreshTokenService {

    fun saveRefreshToken(email: String, refreshToken: String, duration: Duration)

    fun getRefreshToken(email: String): String?
}
