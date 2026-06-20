package com.ai.chatbot.global.common.cursor

import com.ai.chatbot.global.exception.ReturnCode
import com.ai.chatbot.global.exception.ServiceException
import java.nio.charset.StandardCharsets
import java.time.Instant
import java.util.Base64

object CursorUtils {

    private const val DELIMITER = ":"

    fun encode(createdAt: Instant, id: String): String {
        val raw = "$createdAt$DELIMITER$id"
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.toByteArray(StandardCharsets.UTF_8))
    }

    fun encode(createdAt: Instant, id: Long): String = encode(createdAt, id.toString())

    fun decode(cursor: String): CursorData {
        try {
            val raw = String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8)
            val idx = raw.indexOf(DELIMITER)
            if (idx < 0) {
                throw ServiceException(ReturnCode.PAGE_REQUEST_FAIL)
            }
            val createdAt = Instant.parse(raw.substring(0, idx))
            val id = raw.substring(idx + 1)
            return CursorData(createdAt, id)
        } catch (e: ServiceException) {
            throw e
        } catch (e: Exception) {
            throw ServiceException(ReturnCode.PAGE_REQUEST_FAIL)
        }
    }

    data class CursorData(
        val createdAt: Instant,
        val id: String,
    ) {
        fun idAsLong(): Long = id.toLong()
    }
}
