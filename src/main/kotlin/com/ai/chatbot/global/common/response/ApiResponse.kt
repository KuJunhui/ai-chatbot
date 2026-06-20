package com.ai.chatbot.global.common.response

import com.ai.chatbot.global.exception.ReturnCode
import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonPropertyOrder
import java.time.Instant

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonPropertyOrder("success", "code", "message", "data", "page", "timestamp")
data class ApiResponse<T>(
    val success: Boolean,
    val code: String,
    val message: String,
    val data: T? = null,
    val page: PageMeta? = null,
    val timestamp: Instant = Instant.now(),
) {
    companion object {
        fun success(): ApiResponse<Void> =
            ApiResponse(
                success = true,
                code = ReturnCode.SUCCESS.code,
                message = ReturnCode.SUCCESS.message,
            )

        fun <T> success(data: T): ApiResponse<T> =
            ApiResponse(
                success = true,
                code = ReturnCode.SUCCESS.code,
                message = ReturnCode.SUCCESS.message,
                data = data,
            )

        fun <T> success(pageResponse: PageResponse<T>): ApiResponse<List<T>> =
            ApiResponse(
                success = true,
                code = ReturnCode.SUCCESS.code,
                message = ReturnCode.SUCCESS.message,
                data = pageResponse.content,
                page = pageResponse.pageMeta,
            )

        fun <T> failure(rc: ReturnCode): ApiResponse<T> =
            ApiResponse(
                success = false,
                code = rc.code,
                message = rc.message,
            )

        fun <T> failure(rc: ReturnCode, errorData: T): ApiResponse<T> =
            ApiResponse(
                success = false,
                code = rc.code,
                message = rc.message,
                data = errorData,
            )
    }
}
