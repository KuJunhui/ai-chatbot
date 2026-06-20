package com.ai.chatbot.domain.chat.thread.entity

import com.ai.chatbot.global.persistence.BaseEntity
import jakarta.persistence.*
import java.time.Instant

@Entity
@Table(name = "thread")
class Thread(

    @Column(name = "member_id", nullable = false)
    val memberId: Long,

    @Column(name = "last_message_at")
    var lastMessageAt: Instant? = null,
) : BaseEntity() {

    @OneToMany(mappedBy = "thread", cascade = [CascadeType.ALL], orphanRemoval = true)
    val members: MutableList<ThreadMember> = mutableListOf()

    fun addMember(memberId: Long): ThreadMember {
        val member = ThreadMember(memberId = memberId, thread = this)
        members.add(member)
        return member
    }

    fun updateLastMessageAt(messageTime: Instant) {
        if (lastMessageAt == null || messageTime.isAfter(lastMessageAt)) {
            lastMessageAt = messageTime
        }
    }
}
