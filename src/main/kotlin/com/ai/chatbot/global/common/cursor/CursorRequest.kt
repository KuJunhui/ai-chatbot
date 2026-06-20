package com.ai.chatbot.global.common.cursor

data class CursorRequest(
    val cursor: String? = null,
    val size: Int = 20,
)
