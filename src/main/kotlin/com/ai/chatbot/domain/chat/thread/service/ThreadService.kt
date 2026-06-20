package com.ai.chatbot.domain.chat.thread.service

import com.ai.chatbot.domain.chat.thread.dto.ThreadResponse
import com.ai.chatbot.domain.chat.thread.entity.Thread
import com.ai.chatbot.global.common.response.PageResponse
import com.ai.chatbot.global.security.MemberPrincipal

interface ThreadService {

    fun getThreads(principal: MemberPrincipal, cursor: String?, size: Int, sort: String, messageSize: Int): PageResponse<ThreadResponse>

    fun getOrCreateThread(memberId: Long): Thread

    fun deleteThread(threadId: Long, memberId: Long)

    fun validateMembership(threadId: Long, memberId: Long)

    fun findById(threadId: Long): Thread

    fun updateLastMessageAt(threadId: Long)
}
