package com.ai.chatbot.domain.auth.serviceImpl

import com.ai.chatbot.domain.auth.service.RefreshTokenService
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.stereotype.Service
import java.time.Duration
import java.util.concurrent.TimeUnit

@Service
class RefreshTokenServiceImpl(
    private val redisTemplate: StringRedisTemplate,
) : RefreshTokenService {

    companion object {
        private const val KEY_PREFIX = "refresh:"
    }

    override fun saveRefreshToken(email: String, refreshToken: String, duration: Duration) {
        redisTemplate.opsForValue()
            .set(KEY_PREFIX + email, refreshToken, duration.toMillis(), TimeUnit.MILLISECONDS)
    }

    override fun getRefreshToken(email: String): String? {
        return redisTemplate.opsForValue().get(KEY_PREFIX + email)
    }
}
