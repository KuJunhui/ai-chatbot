package com.ai.chatbot.domain.report.service

import com.ai.chatbot.domain.report.dto.ActivityResponse
import com.ai.chatbot.global.security.MemberPrincipal

interface ReportService {

    fun getActivity(principal: MemberPrincipal): ActivityResponse

    fun generateReport(principal: MemberPrincipal): String
}
