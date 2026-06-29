package com.theo.log.domain.jpa.repository

import com.theo.log.domain.jpa.entity.ReviewAnswer
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

@Repository
interface ReviewAnswerRepository : JpaRepository<ReviewAnswer, Long> {

    fun findByReviewIdIn(reviewIds: List<Long>): List<ReviewAnswer>

    fun findByReviewId(reviewId: Long): List<ReviewAnswer>

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM ReviewAnswer a WHERE a.reviewId = :reviewId")
    fun deleteByReviewId(@Param("reviewId") reviewId: Long)
}
