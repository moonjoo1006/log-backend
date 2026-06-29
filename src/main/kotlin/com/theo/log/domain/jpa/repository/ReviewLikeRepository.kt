package com.theo.log.domain.jpa.repository

import com.theo.log.domain.jpa.entity.ReviewLike
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface ReviewLikeRepository : JpaRepository<ReviewLike, Long> {

    fun existsByUserIdAndReviewId(userId: Long, reviewId: Long): Boolean

    fun deleteByUserIdAndReviewId(userId: Long, reviewId: Long)

    fun countByReviewId(reviewId: Long): Long
}