package com.ai.chatbot.domain.report.controller

import com.ai.chatbot.domain.report.dto.ActivityResponse
import com.ai.chatbot.domain.report.service.ReportService
import com.ai.chatbot.global.common.utils.RoleValidator
import com.ai.chatbot.global.config.SecurityConfig
import com.ai.chatbot.global.security.JwtAuthenticationFilter
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.BDDMockito.then
import org.mockito.kotlin.any
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.FilterType
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*

@WebMvcTest(
    controllers = [ReportController::class],
    excludeFilters = [
        ComponentScan.Filter(
            type = FilterType.ASSIGNABLE_TYPE,
            classes = [JwtAuthenticationFilter::class, SecurityConfig::class]
        )
    ],
    excludeAutoConfiguration = [
        SecurityAutoConfiguration::class,
        SecurityFilterAutoConfiguration::class
    ]
)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class ReportControllerTest {

    @Autowired
    lateinit var mvc: MockMvc

    @Autowired
    lateinit var objectMapper: ObjectMapper

    @MockitoBean
    lateinit var reportService: ReportService

    @MockitoBean
    lateinit var roleValidator: RoleValidator

    // =========================================================
    // GET /api/v1/report/activity
    // =========================================================
    @Test
    @DisplayName("GET /api/v1/report/activity → 200 OK & 활동 통계 반환")
    fun getActivity_success() {
        // given
        val response = ActivityResponse(signupCount = 5, loginCount = 10, threadCreationCount = 3)
        given(reportService.getActivity(any())).willReturn(response)

        // when & then
        mvc.perform(get("/api/v1/report/activity"))
            .andExpect(status().isOk)
            .andExpect(content().contentType(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.data.signupCount").value(5))
            .andExpect(jsonPath("$.data.loginCount").value(10))
            .andExpect(jsonPath("$.data.threadCreationCount").value(3))

        then(reportService).should().getActivity(any())
    }

    // =========================================================
    // GET /api/v1/report/csv
    // =========================================================
    @Test
    @DisplayName("GET /api/v1/report/csv → 200 OK & CSV 파일 반환")
    fun generateReport_success() {
        // given
        val csvContent = "thread_id,thread_created_at,member_id,member_email,member_name\n1,2026-06-20T00:00:00Z,1,user@test.com,유저1"
        given(reportService.generateReport(any())).willReturn(csvContent)

        // when & then
        mvc.perform(get("/api/v1/report/csv"))
            .andExpect(status().isOk)
            .andExpect(header().string("Content-Type", "text/csv;charset=UTF-8"))
            .andExpect(header().exists("Content-Disposition"))

        then(reportService).should().generateReport(any())
    }
}
