package com.theo.log.domain.jpa.service

import com.theo.log.domain.jpa.entity.ReviewQuote
import com.theo.log.domain.jpa.repository.ReviewQuoteRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ReviewQuoteService(val reviewQuoteRepository: ReviewQuoteRepository) {

    @Transactional(readOnly = true)
    fun findByReviewIds(reviewIds: List<Long>): List<ReviewQuote> {
        if (reviewIds.isEmpty()) return emptyList()
        return reviewQuoteRepository.findByReviewIdIn(reviewIds)
    }

    @Transactional(readOnly = true)
    fun findByReviewId(reviewId: Long): List<ReviewQuote> {
        return reviewQuoteRepository.findByReviewIdOrderByIdAsc(reviewId)
    }

    @Transactional
    fun replaceForReview(reviewId: Long, quotes: List<QuoteItem>) {
        reviewQuoteRepository.deleteByReviewId(reviewId)
        if (quotes.isEmpty()) return
        reviewQuoteRepository.saveAll(
            quotes.map { ReviewQuote(reviewId = reviewId, quote = it.quote, reason = it.reason) }
        )
    }

    @Transactional
    fun deleteByReview(reviewId: Long) {
        reviewQuoteRepository.deleteByReviewId(reviewId)
    }

    data class QuoteItem(val quote: String, val reason: String?)
}
