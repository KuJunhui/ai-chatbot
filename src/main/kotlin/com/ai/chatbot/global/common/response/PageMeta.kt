package com.ai.chatbot.global.common.response

import com.fasterxml.jackson.annotation.JsonInclude

@JsonInclude(JsonInclude.Include.NON_NULL)
data class PageMeta(
    val size: Int,
    val hasNext: Boolean,
    val nextCursor: String? = null,
) {
    companion object {
        fun of(size: Int, hasNext: Boolean, nextCursor: String?): PageMeta =
            PageMeta(size, hasNext, nextCursor)

        fun empty(): PageMeta = PageMeta(0, false, null)
    }
}
