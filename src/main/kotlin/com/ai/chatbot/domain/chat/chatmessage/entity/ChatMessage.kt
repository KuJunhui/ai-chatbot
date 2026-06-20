package com.ai.chatbot.domain.chat.chatmessage.entity

import com.ai.chatbot.global.persistence.BaseEntity
import jakarta.persistence.*
@Entity
@Table(
    name = "chat_message",
    indexes = [
        Index(name = "idx_thread_created", columnList = "thread_id, createdAt"),
        Index(name = "idx_thread_member_created", columnList = "thread_id, member_id, createdAt"),
    ]
)
class ChatMessage(

    @Column(name = "thread_id", nullable = false)
    val threadId: Long,

    @Column(name = "member_id")
    val memberId: Long? = null,

    @Column(nullable = false, columnDefinition = "TEXT")
    val content: String,

    @Enumerated(EnumType.STRING)
    @Column(name = "author_type", nullable = false)
    val authorType: AuthorType = AuthorType.USER,
) : BaseEntity() {

    companion object {
        fun ofUser(threadId: Long, memberId: Long, content: String) = ChatMessage(
            threadId = threadId,
            memberId = memberId,
            content = content,
            authorType = AuthorType.USER,
        )

        fun ofBot(threadId: Long, content: String) = ChatMessage(
            threadId = threadId,
            memberId = null,
            content = content,
            authorType = AuthorType.BOT,
        )
    }
}
