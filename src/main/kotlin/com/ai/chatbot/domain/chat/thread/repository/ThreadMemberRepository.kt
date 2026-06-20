package com.ai.chatbot.domain.chat.thread.repository

import com.ai.chatbot.domain.chat.thread.entity.ThreadMember
import org.springframework.data.jpa.repository.JpaRepository

interface ThreadMemberRepository : JpaRepository<ThreadMember, Long> {

    fun findByThreadIdAndMemberIdAndDeletedAtIsNull(threadId: Long, memberId: Long): ThreadMember?
}
