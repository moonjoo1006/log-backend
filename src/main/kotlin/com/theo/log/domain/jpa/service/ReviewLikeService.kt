package com.theo.log.domain.jpa.service

import com.theo.log.domain.jpa.entity.ReviewLike
import com.theo.log.domain.jpa.repository.ReviewLikeRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ReviewLikeService(val reviewLikeRepository: ReviewLikeRepository) {

    @Transactional
    fun toggle(userId: Long, reviewId: Long) {
        if (reviewLikeRepository.existsByUserIdAndReviewId(userId, reviewId)) {
            reviewLikeRepository.deleteByUserIdAndReviewId(userId, reviewId)
        } else {
            reviewLikeRepository.save(ReviewLike(userId = userId, reviewId = reviewId))
        }
    }

    @Transactional(readOnly = true)
    fun isLiked(userId: Long, reviewId: Long): Boolean {
        return reviewLikeRepository.existsByUserIdAndReviewId(userId, reviewId)
    }

    @Transactional(readOnly = true)
    fun countByReview(reviewId: Long): Long {
        return reviewLikeRepository.countByReviewId(reviewId)
    }
}