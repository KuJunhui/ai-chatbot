package com.ai.chatbot.domain.chat.thread.controller

import com.ai.chatbot.domain.chat.chatmessage.dto.ChatMessageResponse
import com.ai.chatbot.domain.chat.chatmessage.entity.AuthorType
import com.ai.chatbot.domain.chat.thread.dto.ThreadResponse
import com.ai.chatbot.domain.chat.thread.service.ThreadService
import com.ai.chatbot.domain.member.entity.MemberRole
import com.ai.chatbot.global.common.response.PageMeta
import com.ai.chatbot.global.common.response.PageResponse
import com.ai.chatbot.global.config.SecurityConfig
import com.ai.chatbot.global.exception.GlobalExceptionHandler
import com.ai.chatbot.global.exception.ReturnCode
import com.ai.chatbot.global.exception.ServiceException
import com.ai.chatbot.global.security.JwtAuthenticationFilter
import com.ai.chatbot.global.security.MemberPrincipal
import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.BDDMockito.then
import org.mockito.kotlin.any
import org.mockito.kotlin.doNothing
import org.mockito.kotlin.eq
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.ComponentScan
import org.springframework.context.annotation.FilterType
import org.springframework.context.annotation.Import
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.time.Instant

@WebMvcTest(
    controllers = [ThreadController::class],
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
@Import(GlobalExceptionHandler::class)
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
class ThreadControllerTest {

    @Autowired
    lateinit var mvc: MockMvc

    @Autowired
    lateinit var objectMapper: ObjectMapper

    @MockitoBean
    lateinit var threadService: ThreadService

    private val memberPrincipal = MemberPrincipal(
        id = 1L, email = "user@test.com", name = "유저", role = MemberRole.MEMBER, _password = "encoded"
    )

    private fun withAuth(request: org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder) =
        request.with { req ->
            req.userPrincipal = UsernamePasswordAuthenticationToken(
                memberPrincipal, null, listOf(SimpleGrantedAuthority("ROLE_MEMBER"))
            )
            req
        }

    // =========================================================
    // GET /api/v1/thread
    // =========================================================
    @Nested
    @DisplayName("GET /api/v1/thread")
    inner class GetThreads {

        @Test
        @DisplayName("200 OK & 스레드 목록 반환")
        fun success() {
            val now = Instant.now()
            val messages = listOf(
                ChatMessageResponse(1L, 10L, 1L, "안녕하세요", AuthorType.USER, now),
                ChatMessageResponse(2L, 10L, null, "반갑습니다!", AuthorType.BOT, now),
            )
            val threads = listOf(
                ThreadResponse(id = 10L, lastMessageAt = now, createdAt = now, messages = messages)
            )
            val pageResponse = PageResponse(threads, PageMeta(size = 15, hasNext = false))

            given(threadService.getThreads(any(), any(), any(), any(), any())).willReturn(pageResponse)

            mvc.perform(withAuth(get("/api/v1/thread")))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").isArray)
                .andExpect(jsonPath("$.data[0].id").value(10))
                .andExpect(jsonPath("$.data[0].messages").isArray)
                .andExpect(jsonPath("$.data[0].messages[0].content").value("안녕하세요"))
        }

        @Test
        @DisplayName("쿼리 파라미터로 cursor, size, sort, messageSize를 전달할 수 있다")
        fun withQueryParams() {
            val pageResponse = PageResponse(emptyList<ThreadResponse>(), PageMeta(size = 5, hasNext = false))
            given(threadService.getThreads(any(), any(), any(), any(), any())).willReturn(pageResponse)

            mvc.perform(
                withAuth(
                    get("/api/v1/thread")
                        .param("cursor", "dGVzdEN1cnNvcg")
                        .param("size", "5")
                        .param("sort", "ASC")
                        .param("messageSize", "10")
                )
            )
                .andExpect(status().isOk)

            then(threadService).should().getThreads(any(), eq("dGVzdEN1cnNvcg"), eq(5), eq("ASC"), eq(10))
        }

        @Test
        @DisplayName("기본 파라미터가 적용된다 (cursor=null, size=15, sort=DESC, messageSize=20)")
        fun defaultParams() {
            val pageResponse = PageResponse(emptyList<ThreadResponse>(), PageMeta(size = 15, hasNext = false))
            given(threadService.getThreads(any(), any(), any(), any(), any())).willReturn(pageResponse)

            mvc.perform(withAuth(get("/api/v1/thread")))
                .andExpect(status().isOk)

            then(threadService).should().getThreads(any(), eq(null), eq(15), eq("DESC"), eq(20))
        }

        @Test
        @DisplayName("hasNext=true이면 page.nextCursor가 존재한다")
        fun pagination_nextCursor() {
            val threads = listOf(
                ThreadResponse(id = 1L, lastMessageAt = Instant.now(), createdAt = Instant.now())
            )
            val pageResponse = PageResponse(threads, PageMeta(size = 1, hasNext = true, nextCursor = "nextCursorValue"))
            given(threadService.getThreads(any(), any(), any(), any(), any())).willReturn(pageResponse)

            mvc.perform(withAuth(get("/api/v1/thread")))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.page.hasNext").value(true))
                .andExpect(jsonPath("$.page.nextCursor").value("nextCursorValue"))
        }
    }

    // =========================================================
    // DELETE /api/v1/thread/{threadId}
    // =========================================================
    @Nested
    @DisplayName("DELETE /api/v1/thread/{threadId}")
    inner class DeleteThread {

        @Test
        @DisplayName("200 OK & 삭제 성공")
        fun success() {
            doNothing().whenever(threadService).deleteThread(eq(10L), any())

            mvc.perform(withAuth(delete("/api/v1/thread/10")))
                .andExpect(status().isOk)
                .andExpect(jsonPath("$.success").value(true))
        }

        @Test
        @DisplayName("존재하지 않는 스레드 삭제 시 404")
        fun notFound() {
            whenever(threadService.deleteThread(eq(99999L), any()))
                .thenThrow(ServiceException(ReturnCode.THREAD_NOT_FOUND))

            mvc.perform(withAuth(delete("/api/v1/thread/99999")))
                .andExpect(status().isNotFound)
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("THREAD_001"))
        }

        @Test
        @DisplayName("다른 유저의 스레드 삭제 시 403")
        fun forbidden() {
            whenever(threadService.deleteThread(eq(10L), any()))
                .thenThrow(ServiceException(ReturnCode.FORBIDDEN))

            mvc.perform(withAuth(delete("/api/v1/thread/10")))
                .andExpect(status().isForbidden)
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("COMMON_403"))
        }
    }
}
