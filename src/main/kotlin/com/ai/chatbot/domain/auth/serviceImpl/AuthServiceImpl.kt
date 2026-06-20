package com.ai.chatbot.domain.auth.serviceImpl

import com.ai.chatbot.domain.auth.dto.LoginRequest
import com.ai.chatbot.domain.auth.dto.LoginResponse
import com.ai.chatbot.domain.auth.service.AuthService
import com.ai.chatbot.domain.auth.service.RefreshTokenService
import com.ai.chatbot.domain.member.repository.MemberRepository
import com.ai.chatbot.domain.report.entity.ActivityLog
import com.ai.chatbot.domain.report.entity.ActivityType
import com.ai.chatbot.domain.report.repository.ActivityLogRepository
import com.ai.chatbot.global.exception.ReturnCode
import com.ai.chatbot.global.exception.ServiceException
import com.ai.chatbot.global.security.JwtTokenProvider
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.stereotype.Service

@Service
class AuthServiceImpl(
    private val memberRepository: MemberRepository,
    private val passwordEncoder: PasswordEncoder,
    private val jwtTokenProvider: JwtTokenProvider,
    private val refreshTokenService: RefreshTokenService,
    private val activityLogRepository: ActivityLogRepository,
) : AuthService {

    override fun login(request: LoginRequest): LoginResponse {
        val member = memberRepository.findByEmail(request.email)
            .orElseThrow { ServiceException(ReturnCode.INVALID_CREDENTIALS) }

        if (!passwordEncoder.matches(request.password, member.password)) {
            throw ServiceException(ReturnCode.INVALID_CREDENTIALS)
        }

        val accessToken = jwtTokenProvider.generateToken(
            member.email, "ACCESS", jwtTokenProvider.accessTokenExpiration
        )
        val refreshToken = jwtTokenProvider.generateToken(
            member.email, "REFRESH", jwtTokenProvider.refreshTokenExpiration
        )

        refreshTokenService.saveRefreshToken(
            member.email, refreshToken, jwtTokenProvider.refreshTokenExpiration
        )

        activityLogRepository.save(ActivityLog(type = ActivityType.LOGIN, memberId = member.id))

        return LoginResponse(accessToken = accessToken, refreshToken = refreshToken)
    }
}
