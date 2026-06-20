package com.ai.chatbot.domain.chat.chatmessage.repository

import com.ai.chatbot.domain.chat.chatmessage.entity.ChatMessage
import org.springframework.data.domain.Pageable
import org.springframework.data.domain.Sort
import org.springframework.data.jpa.repository.JpaRepository

interface ChatMessageRepository : JpaRepository<ChatMessage, Long> {

    fun findByThreadIdAndDeletedAtIsNull(threadId: Long, pageable: Pageable): List<ChatMessage>

    fun findByThreadIdAndDeletedAtIsNull(threadId: Long, sort: Sort): List<ChatMessage>

    fun findByThreadIdInAndDeletedAtIsNullOrderByCreatedAtAsc(threadIds: List<Long>): List<ChatMessage>
}
