package com.theo.log.domain.jpa.repository

import com.theo.log.domain.jpa.entity.ReviewQuestion
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

@Repository
interface ReviewQuestionRepository : JpaRepository<ReviewQuestion, Long> {

    fun findByReviewIdIn(reviewIds: List<Long>): List<ReviewQuestion>

    fun findByReviewIdOrderBySequenceAsc(reviewId: Long): List<ReviewQuestion>

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM ReviewQuestion q WHERE q.reviewId = :reviewId")
    fun deleteByReviewId(@Param("reviewId") reviewId: Long)
}
