package com.ai.chatbot.domain.report.controller

import com.ai.chatbot.domain.report.dto.ActivityResponse
import com.ai.chatbot.domain.report.service.ReportService
import com.ai.chatbot.global.common.response.ApiResponse
import com.ai.chatbot.global.security.MemberPrincipal
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.core.annotation.AuthenticationPrincipal
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/report")
class ReportController(
    private val reportService: ReportService,
) {

    @GetMapping("/activity")
    fun getActivity(
        @AuthenticationPrincipal principal: MemberPrincipal,
    ): ResponseEntity<ApiResponse<ActivityResponse>> {
        val response = reportService.getActivity(principal)
        return ResponseEntity.ok(ApiResponse.success(response))
    }

    @GetMapping("/csv")
    fun generateReport(
        @AuthenticationPrincipal principal: MemberPrincipal,
    ): ResponseEntity<ByteArray> {
        val csv = reportService.generateReport(principal)
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=report.csv")
            .contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
            .body(csv.toByteArray(Charsets.UTF_8))
    }
}
