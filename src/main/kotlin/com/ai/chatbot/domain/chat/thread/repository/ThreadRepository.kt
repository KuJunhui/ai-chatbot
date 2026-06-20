package com.ai.chatbot.domain.chat.thread.repository

import com.ai.chatbot.domain.chat.thread.entity.Thread
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.time.Instant

interface ThreadRepository : JpaRepository<Thread, Long> {

    @Query("""
        SELECT t FROM Thread t
        JOIN t.members tm
        WHERE tm.memberId = :memberId
        AND t.deletedAt IS NULL
        AND tm.deletedAt IS NULL
        ORDER BY t.lastMessageAt DESC NULLS LAST
    """)
    fun findAllByMemberId(memberId: Long): List<Thread>

    @Query("""
        SELECT t FROM Thread t
        WHERE t.memberId = :memberId
        AND t.deletedAt IS NULL
        ORDER BY t.lastMessageAt DESC NULLS LAST
    """)
    fun findLatestByMemberId(memberId: Long, pageable: Pageable): List<Thread>

    // cursor 페이지네이션: DESC (최신순)
    @Query("""
        SELECT t FROM Thread t
        JOIN t.members tm
        WHERE tm.memberId = :memberId
        AND t.deletedAt IS NULL AND tm.deletedAt IS NULL
        ORDER BY t.createdAt DESC, t.id DESC
    """)
    fun findByMemberIdDesc(memberId: Long, pageable: Pageable): List<Thread>

    @Query("""
        SELECT t FROM Thread t
        JOIN t.members tm
        WHERE tm.memberId = :memberId
        AND t.deletedAt IS NULL AND tm.deletedAt IS NULL
        AND (t.createdAt < :cursorCreatedAt OR (t.createdAt = :cursorCreatedAt AND t.id < :cursorId))
        ORDER BY t.createdAt DESC, t.id DESC
    """)
    fun findByMemberIdWithCursorDesc(memberId: Long, cursorCreatedAt: Instant, cursorId: Long, pageable: Pageable): List<Thread>

    // cursor 페이지네이션: ASC (오래된순)
    @Query("""
        SELECT t FROM Thread t
        JOIN t.members tm
        WHERE tm.memberId = :memberId
        AND t.deletedAt IS NULL AND tm.deletedAt IS NULL
        ORDER BY t.createdAt ASC, t.id ASC
    """)
    fun findByMemberIdAsc(memberId: Long, pageable: Pageable): List<Thread>

    @Query("""
        SELECT t FROM Thread t
        JOIN t.members tm
        WHERE tm.memberId = :memberId
        AND t.deletedAt IS NULL AND tm.deletedAt IS NULL
        AND (t.createdAt > :cursorCreatedAt OR (t.createdAt = :cursorCreatedAt AND t.id > :cursorId))
        ORDER BY t.createdAt ASC, t.id ASC
    """)
    fun findByMemberIdWithCursorAsc(memberId: Long, cursorCreatedAt: Instant, cursorId: Long, pageable: Pageable): List<Thread>

    // 관리자용: 전체 스레드 조회 (cursor 페이지네이션)
    @Query("""
        SELECT t FROM Thread t
        WHERE t.deletedAt IS NULL
        ORDER BY t.createdAt DESC, t.id DESC
    """)
    fun findAllDesc(pageable: Pageable): List<Thread>

    @Query("""
        SELECT t FROM Thread t
        WHERE t.deletedAt IS NULL
        AND (t.createdAt < :cursorCreatedAt OR (t.createdAt = :cursorCreatedAt AND t.id < :cursorId))
        ORDER BY t.createdAt DESC, t.id DESC
    """)
    fun findAllWithCursorDesc(cursorCreatedAt: Instant, cursorId: Long, pageable: Pageable): List<Thread>

    @Query("""
        SELECT t FROM Thread t
        WHERE t.deletedAt IS NULL
        ORDER BY t.createdAt ASC, t.id ASC
    """)
    fun findAllAsc(pageable: Pageable): List<Thread>

    @Query("""
        SELECT t FROM Thread t
        WHERE t.deletedAt IS NULL
        AND (t.createdAt > :cursorCreatedAt OR (t.createdAt = :cursorCreatedAt AND t.id > :cursorId))
        ORDER BY t.createdAt ASC, t.id ASC
    """)
    fun findAllWithCursorAsc(cursorCreatedAt: Instant, cursorId: Long, pageable: Pageable): List<Thread>

    fun findAllByCreatedAtAfterAndDeletedAtIsNull(since: Instant): List<Thread>
}
