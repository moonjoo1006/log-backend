package com.theo.log.domain.jpa.service

import com.theo.log.domain.jpa.entity.ReviewAnswer
import com.theo.log.domain.jpa.repository.ReviewAnswerRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ReviewAnswerService(val reviewAnswerRepository: ReviewAnswerRepository) {

    @Transactional(readOnly = true)
    fun findByReviewIds(reviewIds: List<Long>): List<ReviewAnswer> {
        if (reviewIds.isEmpty()) return emptyList()
        return reviewAnswerRepository.findByReviewIdIn(reviewIds)
    }

    @Transactional(readOnly = true)
    fun findByReviewId(reviewId: Long): List<ReviewAnswer> {
        return reviewAnswerRepository.findByReviewId(reviewId)
    }

    @Transactional
    fun replaceForReview(reviewId: Long, sequenceToQuestionId: Map<Int, Long>, items: List<AnswerItem>) {
        reviewAnswerRepository.deleteByReviewId(reviewId)
        if (items.isEmpty()) return
        reviewAnswerRepository.saveAll(
            items.mapIndexed { idx, item ->
                val questionId = sequenceToQuestionId[idx] ?: error("질문 ID 매핑 오류 (sequence=$idx)")
                ReviewAnswer(reviewId = reviewId, reviewQuestionId = questionId, answer = item.answer)
            }
        )
    }

    @Transactional
    fun deleteByReview(reviewId: Long) {
        reviewAnswerRepository.deleteByReviewId(reviewId)
    }

    data class AnswerItem(val answer: String)
}
