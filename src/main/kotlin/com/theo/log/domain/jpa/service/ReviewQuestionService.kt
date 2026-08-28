package com.theo.log.domain.jpa.service

import com.theo.log.domain.jpa.entity.ReviewQuestion
import com.theo.log.domain.jpa.repository.ReviewQuestionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ReviewQuestionService(val reviewQuestionRepository: ReviewQuestionRepository) {

    @Transactional(readOnly = true)
    fun findByReviewIds(reviewIds: List<Long>): List<ReviewQuestion> {
        if (reviewIds.isEmpty()) return emptyList()
        return reviewQuestionRepository.findByReviewIdIn(reviewIds)
    }

    @Transactional(readOnly = true)
    fun findByReviewId(reviewId: Long): List<ReviewQuestion> {
        return reviewQuestionRepository.findByReviewIdOrderBySequenceAsc(reviewId)
    }

    @Transactional
    fun replaceForReview(reviewId: Long, items: List<QuestionAnswerItem>): Map<Int, Long> {
        reviewQuestionRepository.deleteByReviewId(reviewId)
        if (items.isEmpty()) return emptyMap()
        val saved = reviewQuestionRepository.saveAll(
            items.mapIndexed { idx, item ->
                ReviewQuestion(reviewId = reviewId, question = item.question, sequence = idx)
            }
        )
        return saved.associate { it.sequence to it.id }
    }

    @Transactional
    fun deleteByReview(reviewId: Long) {
        reviewQuestionRepository.deleteByReviewId(reviewId)
    }

    data class QuestionAnswerItem(val question: String, val answer: String)
}
