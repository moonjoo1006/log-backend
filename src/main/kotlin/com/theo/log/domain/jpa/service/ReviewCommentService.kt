package com.theo.log.domain.jpa.service

import com.theo.log.domain.jpa.entity.ReviewComment
import com.theo.log.domain.jpa.entity.User
import com.theo.log.domain.jpa.repository.ReviewCommentRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ReviewCommentService(val reviewCommentRepository: ReviewCommentRepository) {

    @Transactional(readOnly = true)
    fun countByReview(reviewId: Long): Long {
        return reviewCommentRepository.countByReviewIdAndStatus(reviewId)
    }

    @Transactional(readOnly = true)
    fun findByReview(reviewId: Long, page: Int, size: Int): Page<ReviewComment> {
        return reviewCommentRepository.findByReviewIdAndStatus(
            reviewId = reviewId,
            pageable = PageRequest.of(page, size, Sort.by("id").descending()),
        )
    }

    @Transactional
    fun create(reviewId: Long, user: User, content: String): ReviewComment {
        return reviewCommentRepository.save(
            ReviewComment(reviewId = reviewId, user = user, content = content)
        )
    }
}