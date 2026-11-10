package com.theo.log.domain.jpa.repository

import com.theo.log.domain.common.CommentStatus
import com.theo.log.domain.jpa.entity.ReviewComment
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

@Repository
interface ReviewCommentRepository : JpaRepository<ReviewComment, Long> {

    fun countByReviewIdAndStatus(reviewId: Long, status: CommentStatus = CommentStatus.ACTIVE): Long

    fun findByReviewId(reviewId: Long): List<ReviewComment>

    fun deleteByReviewId(reviewId: Long)

    fun findByUser_Id(userId: Long): List<ReviewComment>

    @Query(
        value = "SELECT c FROM ReviewComment c JOIN FETCH c.user WHERE c.reviewId = :reviewId AND c.status = :status",
        countQuery = "SELECT COUNT(c) FROM ReviewComment c WHERE c.reviewId = :reviewId AND c.status = :status",
    )
    fun findByReviewIdAndStatus(
        @Param("reviewId") reviewId: Long,
        @Param("status") status: CommentStatus = CommentStatus.ACTIVE,
        pageable: Pageable,
    ): Page<ReviewComment>

    /** [reviewId, 댓글 수] 목록. 댓글이 0인 리뷰는 결과에 없다. */
    @Query(
        """
        SELECT c.reviewId, COUNT(c) FROM ReviewComment c
        WHERE c.reviewId IN :reviewIds AND c.status = :status
        GROUP BY c.reviewId
        """
    )
    fun countGroupByReviewIds(
        @Param("reviewIds") reviewIds: List<Long>,
        @Param("status") status: CommentStatus = CommentStatus.ACTIVE,
    ): List<Array<Any>>

    @Query(
        """
        SELECT COUNT(c) FROM ReviewComment c
        WHERE c.status = :status
          AND c.reviewId IN (SELECT r.id FROM Review r WHERE r.content.id = :contentId)
        """
    )
    fun countByContentId(
        @Param("contentId") contentId: Long,
        @Param("status") status: CommentStatus = CommentStatus.ACTIVE,
    ): Long
}