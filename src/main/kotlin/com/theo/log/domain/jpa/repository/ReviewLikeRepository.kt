package com.theo.log.domain.jpa.repository

import com.theo.log.domain.jpa.entity.ReviewLike
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

@Repository
interface ReviewLikeRepository : JpaRepository<ReviewLike, Long> {

    fun existsByUserIdAndReviewId(userId: Long, reviewId: Long): Boolean

    fun deleteByUserIdAndReviewId(userId: Long, reviewId: Long)

    fun deleteByReviewId(reviewId: Long)

    fun deleteByUserId(userId: Long)

    fun countByReviewId(reviewId: Long): Long

    /** [reviewId, 좋아요 수] 목록. 좋아요가 0인 리뷰는 결과에 없다. */
    @Query("SELECT l.reviewId, COUNT(l) FROM ReviewLike l WHERE l.reviewId IN :reviewIds GROUP BY l.reviewId")
    fun countGroupByReviewIds(@Param("reviewIds") reviewIds: List<Long>): List<Array<Any>>

    @Query("SELECT l.reviewId FROM ReviewLike l WHERE l.userId = :userId AND l.reviewId IN :reviewIds")
    fun findLikedReviewIds(@Param("userId") userId: Long, @Param("reviewIds") reviewIds: List<Long>): List<Long>
}