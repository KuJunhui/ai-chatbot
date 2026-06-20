package com.ai.chatbot.domain.chat.feedback.repository

import com.ai.chatbot.domain.chat.feedback.entity.Feedback
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.time.Instant

interface FeedbackRepository : JpaRepository<Feedback, Long> {

    fun existsByMemberIdAndThreadId(memberId: Long, threadId: Long): Boolean

    // 일반 사용자 조회 (DESC)
    @Query("""
        SELECT f FROM Feedback f
        WHERE f.memberId = :memberId
        AND f.deletedAt IS NULL
        ORDER BY f.createdAt DESC, f.id DESC
    """)
    fun findByMemberIdDesc(memberId: Long, pageable: Pageable): List<Feedback>

    @Query("""
        SELECT f FROM Feedback f
        WHERE f.memberId = :memberId
        AND f.deletedAt IS NULL
        AND (f.createdAt < :cursorCreatedAt OR (f.createdAt = :cursorCreatedAt AND f.id < :cursorId))
        ORDER BY f.createdAt DESC, f.id DESC
    """)
    fun findByMemberIdWithCursorDesc(memberId: Long, cursorCreatedAt: Instant, cursorId: Long, pageable: Pageable): List<Feedback>

    // 일반 사용자 조회 (ASC)
    @Query("""
        SELECT f FROM Feedback f
        WHERE f.memberId = :memberId
        AND f.deletedAt IS NULL
        ORDER BY f.createdAt ASC, f.id ASC
    """)
    fun findByMemberIdAsc(memberId: Long, pageable: Pageable): List<Feedback>

    @Query("""
        SELECT f FROM Feedback f
        WHERE f.memberId = :memberId
        AND f.deletedAt IS NULL
        AND (f.createdAt > :cursorCreatedAt OR (f.createdAt = :cursorCreatedAt AND f.id > :cursorId))
        ORDER BY f.createdAt ASC, f.id ASC
    """)
    fun findByMemberIdWithCursorAsc(memberId: Long, cursorCreatedAt: Instant, cursorId: Long, pageable: Pageable): List<Feedback>

    // 일반 사용자 조회 + isPositive 필터 (DESC)
    @Query("""
        SELECT f FROM Feedback f
        WHERE f.memberId = :memberId AND f.isPositive = :isPositive
        AND f.deletedAt IS NULL
        ORDER BY f.createdAt DESC, f.id DESC
    """)
    fun findByMemberIdAndIsPositiveDesc(memberId: Long, isPositive: Boolean, pageable: Pageable): List<Feedback>

    @Query("""
        SELECT f FROM Feedback f
        WHERE f.memberId = :memberId AND f.isPositive = :isPositive
        AND f.deletedAt IS NULL
        AND (f.createdAt < :cursorCreatedAt OR (f.createdAt = :cursorCreatedAt AND f.id < :cursorId))
        ORDER BY f.createdAt DESC, f.id DESC
    """)
    fun findByMemberIdAndIsPositiveWithCursorDesc(memberId: Long, isPositive: Boolean, cursorCreatedAt: Instant, cursorId: Long, pageable: Pageable): List<Feedback>

    // 일반 사용자 조회 + isPositive 필터 (ASC)
    @Query("""
        SELECT f FROM Feedback f
        WHERE f.memberId = :memberId AND f.isPositive = :isPositive
        AND f.deletedAt IS NULL
        ORDER BY f.createdAt ASC, f.id ASC
    """)
    fun findByMemberIdAndIsPositiveAsc(memberId: Long, isPositive: Boolean, pageable: Pageable): List<Feedback>

    @Query("""
        SELECT f FROM Feedback f
        WHERE f.memberId = :memberId AND f.isPositive = :isPositive
        AND f.deletedAt IS NULL
        AND (f.createdAt > :cursorCreatedAt OR (f.createdAt = :cursorCreatedAt AND f.id > :cursorId))
        ORDER BY f.createdAt ASC, f.id ASC
    """)
    fun findByMemberIdAndIsPositiveWithCursorAsc(memberId: Long, isPositive: Boolean, cursorCreatedAt: Instant, cursorId: Long, pageable: Pageable): List<Feedback>

    // 관리자 전체 조회 (DESC)
    @Query("""
        SELECT f FROM Feedback f
        WHERE f.deletedAt IS NULL
        ORDER BY f.createdAt DESC, f.id DESC
    """)
    fun findAllDesc(pageable: Pageable): List<Feedback>

    @Query("""
        SELECT f FROM Feedback f
        WHERE f.deletedAt IS NULL
        AND (f.createdAt < :cursorCreatedAt OR (f.createdAt = :cursorCreatedAt AND f.id < :cursorId))
        ORDER BY f.createdAt DESC, f.id DESC
    """)
    fun findAllWithCursorDesc(cursorCreatedAt: Instant, cursorId: Long, pageable: Pageable): List<Feedback>

    // 관리자 전체 조회 (ASC)
    @Query("""
        SELECT f FROM Feedback f
        WHERE f.deletedAt IS NULL
        ORDER BY f.createdAt ASC, f.id ASC
    """)
    fun findAllAsc(pageable: Pageable): List<Feedback>

    @Query("""
        SELECT f FROM Feedback f
        WHERE f.deletedAt IS NULL
        AND (f.createdAt > :cursorCreatedAt OR (f.createdAt = :cursorCreatedAt AND f.id > :cursorId))
        ORDER BY f.createdAt ASC, f.id ASC
    """)
    fun findAllWithCursorAsc(cursorCreatedAt: Instant, cursorId: Long, pageable: Pageable): List<Feedback>

    // 관리자 전체 조회 + isPositive 필터 (DESC)
    @Query("""
        SELECT f FROM Feedback f
        WHERE f.isPositive = :isPositive
        AND f.deletedAt IS NULL
        ORDER BY f.createdAt DESC, f.id DESC
    """)
    fun findAllByIsPositiveDesc(isPositive: Boolean, pageable: Pageable): List<Feedback>

    @Query("""
        SELECT f FROM Feedback f
        WHERE f.isPositive = :isPositive
        AND f.deletedAt IS NULL
        AND (f.createdAt < :cursorCreatedAt OR (f.createdAt = :cursorCreatedAt AND f.id < :cursorId))
        ORDER BY f.createdAt DESC, f.id DESC
    """)
    fun findAllByIsPositiveWithCursorDesc(isPositive: Boolean, cursorCreatedAt: Instant, cursorId: Long, pageable: Pageable): List<Feedback>

    // 관리자 전체 조회 + isPositive 필터 (ASC)
    @Query("""
        SELECT f FROM Feedback f
        WHERE f.isPositive = :isPositive
        AND f.deletedAt IS NULL
        ORDER BY f.createdAt ASC, f.id ASC
    """)
    fun findAllByIsPositiveAsc(isPositive: Boolean, pageable: Pageable): List<Feedback>

    @Query("""
        SELECT f FROM Feedback f
        WHERE f.isPositive = :isPositive
        AND f.deletedAt IS NULL
        AND (f.createdAt > :cursorCreatedAt OR (f.createdAt = :cursorCreatedAt AND f.id > :cursorId))
        ORDER BY f.createdAt ASC, f.id ASC
    """)
    fun findAllByIsPositiveWithCursorAsc(isPositive: Boolean, cursorCreatedAt: Instant, cursorId: Long, pageable: Pageable): List<Feedback>
}
