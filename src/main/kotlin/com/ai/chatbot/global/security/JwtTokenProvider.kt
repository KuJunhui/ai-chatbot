package com.ai.chatbot.global.security

import io.jsonwebtoken.Claims
import io.jsonwebtoken.ExpiredJwtException
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.time.Duration
import java.time.Instant
import java.util.*
import javax.crypto.SecretKey

@Component
class JwtTokenProvider(
    @Value("\${jwt.secret-key}") secretKey: String,
    @Value("\${jwt.access-token-expiration}") val accessTokenExpiration: Duration,
    @Value("\${jwt.refresh-token-expiration}") val refreshTokenExpiration: Duration,
) {
    private val log = LoggerFactory.getLogger(JwtTokenProvider::class.java)
    private val key: SecretKey = Keys.hmacShaKeyFor(Base64.getDecoder().decode(secretKey))

    fun generateToken(email: String, type: String, expiration: Duration): String {
        val now = Instant.now()
        return Jwts.builder()
            .subject(email)
            .id(UUID.randomUUID().toString())
            .claim("tokenType", type)
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plus(expiration)))
            .signWith(key, Jwts.SIG.HS256)
            .compact()
    }

    fun validateAccessToken(token: String): Boolean = validateToken(token, "ACCESS")

    fun validateRefreshToken(token: String): Boolean = validateToken(token, "REFRESH")

    private fun validateToken(token: String, expectedType: String): Boolean {
        return try {
            val claims = parse(token)
            val tokenType = claims.get("tokenType", String::class.java)
            if (expectedType != tokenType) {
                log.warn("토큰 타입 불일치: expected={}, actual={}", expectedType, tokenType)
                return false
            }
            true
        } catch (e: ExpiredJwtException) {
            log.warn("토큰이 만료되었습니다: {}", e.message)
            false
        } catch (e: Exception) {
            log.warn("유효하지 않은 토큰입니다: {}", e.message)
            false
        }
    }

    fun getEmailFromToken(token: String): String = parse(token).subject

    fun getJti(token: String): String = parse(token).id

    fun getRemainingSeconds(token: String): Long {
        val exp = parse(token).expiration
        val diffMs = exp.time - System.currentTimeMillis()
        return maxOf(0, diffMs / 1000)
    }

    private fun parse(token: String): Claims {
        return Jwts.parser()
            .verifyWith(key)
            .build()
            .parseSignedClaims(token)
            .payload
    }
}
