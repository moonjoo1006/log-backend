package com.theo.log.domain.jpa.repository

import com.theo.log.domain.jpa.entity.ReviewQuote
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

@Repository
interface ReviewQuoteRepository : JpaRepository<ReviewQuote, Long> {

    fun findByReviewIdIn(reviewIds: List<Long>): List<ReviewQuote>

    fun findByReviewIdOrderBySequenceAsc(reviewId: Long): List<ReviewQuote>

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM ReviewQuote q WHERE q.reviewId = :reviewId")
    fun deleteByReviewId(@Param("reviewId") reviewId: Long)
}
