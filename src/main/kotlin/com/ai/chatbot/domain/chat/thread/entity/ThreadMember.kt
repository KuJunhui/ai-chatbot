package com.ai.chatbot.domain.chat.thread.entity

import com.ai.chatbot.global.persistence.BaseEntity
import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(name = "thread_member")
class ThreadMember(

    @Column(name = "member_id", nullable = false)
    val memberId: Long,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "thread_id", nullable = false)
    val thread: Thread,

    @Column(name = "last_read_at")
    var lastReadAt: Instant? = null,
) : BaseEntity() {

    fun updateLastReadAt(readAt: Instant) {
        this.lastReadAt = readAt
    }
}
