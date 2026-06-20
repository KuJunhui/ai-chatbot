package com.ai.chatbot.global.exception

class ServiceException(
    val returnCode: ReturnCode,
    override val message: String = returnCode.message,
) : RuntimeException(message)
