package com.ai.chatbot.global.common.utils

import com.ai.chatbot.domain.member.entity.MemberRole
import com.ai.chatbot.global.exception.ReturnCode
import com.ai.chatbot.global.exception.ServiceException
import com.ai.chatbot.global.security.MemberPrincipal
import org.springframework.stereotype.Component

@Component
class RoleValidator {

    fun validateMemberRole(principal: MemberPrincipal) {
        if (principal.role != MemberRole.MEMBER) {
            throw ServiceException(ReturnCode.FORBIDDEN)
        }
    }

    fun validateAdminRole(principal: MemberPrincipal) {
        if (principal.role != MemberRole.ADMIN) {
            throw ServiceException(ReturnCode.FORBIDDEN)
        }
    }

    fun isAdmin(principal: MemberPrincipal): Boolean =
        principal.role == MemberRole.ADMIN
}
