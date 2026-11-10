package com.theo.log.domain.jpa.repository

import com.theo.log.domain.common.ReviewStatus
import com.theo.log.domain.jpa.entity.Review
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

/**
 * 미처리(PENDING) 신고가 달린 리뷰를 제외하는 조건. 승인된 신고는 대상이 BLOCKED가 되어
 * status 조건에서 이미 걸러지므로 여기서는 판정 전인 것만 본다.
 * report는 소프트 참조라 연관관계가 없어 targetId로 직접 잇는다. 별칭이 r인 Review 쿼리에만 붙인다.
 */
private const val EXCLUDE_PENDING_REPORTED = """
    AND NOT EXISTS (
        SELECT 1 FROM Report rp
        WHERE rp.targetId = r.id
          AND rp.targetType = com.theo.log.domain.common.ReportTargetType.REVIEW
          AND rp.status = com.theo.log.domain.common.ReportStatus.PENDING
    )
"""

@Repository
interface ReviewRepository : JpaRepository<Review, Long> {

    /** 어드민 집계용. 신고 여부와 무관한 전체 수. */
    fun countByContentIdAndStatus(contentId: Long, status: ReviewStatus): Long

    /** 사용자 화면 집계용. 목록에서 빠지는 신고된 리뷰를 수에서도 뺀다. */
    @Query(
        "SELECT COUNT(r) FROM Review r WHERE r.content.id = :contentId AND r.status = :status" +
            EXCLUDE_PENDING_REPORTED
    )
    fun countVisibleByContentIdAndStatus(
        @Param("contentId") contentId: Long,
        @Param("status") status: ReviewStatus,
    ): Long

    @Query("SELECT AVG(r.rating) FROM Review r WHERE r.content.id = :contentId AND r.status = :status AND r.rating IS NOT NULL")
    fun averageRatingByContentId(
        @Param("contentId") contentId: Long,
        @Param("status") status: ReviewStatus,
    ): Double?

    /** 탈퇴 정리용. 상태와 무관하게 그 유저의 리뷰 전부. */
    fun findByUser_Id(userId: Long): List<Review>

    fun findByUser_IdAndContent_IdAndStatusIn(userId: Long, contentId: Long, statuses: List<ReviewStatus>): Review?

    /** 본인 목록·임시저장용. 신고된 리뷰도 작성자에게는 보여준다(isReported로 표시). */
    @Query("SELECT r FROM Review r JOIN FETCH r.content WHERE r.user.id = :userId AND r.status = :status ORDER BY r.id DESC")
    fun findByUserIdAndStatus(
        @Param("userId") userId: Long,
        @Param("status") status: ReviewStatus,
    ): List<Review>

    /** 남에게 보이는 특정 유저의 리뷰 목록. */
    @Query(
        "SELECT r FROM Review r JOIN FETCH r.content WHERE r.user.id = :userId AND r.status = :status" +
            EXCLUDE_PENDING_REPORTED + " ORDER BY r.id DESC"
    )
    fun findVisibleByUserIdAndStatus(
        @Param("userId") userId: Long,
        @Param("status") status: ReviewStatus,
    ): List<Review>

    @Query(
        value = "SELECT r FROM Review r JOIN FETCH r.user WHERE r.content.id = :contentId AND r.status = :status" +
            EXCLUDE_PENDING_REPORTED,
        countQuery = "SELECT COUNT(r) FROM Review r WHERE r.content.id = :contentId AND r.status = :status" +
            EXCLUDE_PENDING_REPORTED,
    )
    fun findByContentIdAndStatus(
        @Param("contentId") contentId: Long,
        @Param("status") status: ReviewStatus = ReviewStatus.PUBLISHED,
        pageable: Pageable,
    ): Page<Review>
}
