package com.ai.chatbot.global.common.response

import com.fasterxml.jackson.annotation.JsonInclude

@JsonInclude(JsonInclude.Include.NON_NULL)
data class PageResponse<T>(
    val content: List<T>,
    val pageMeta: PageMeta,
) {
    companion object {
        fun <T> of(content: List<T>, size: Int, hasNext: Boolean, nextCursor: String?): PageResponse<T> =
            PageResponse(content, PageMeta.of(size, hasNext, nextCursor))

        fun <T> of(content: List<T>): PageResponse<T> =
            PageResponse(content, PageMeta.empty())
    }
}
