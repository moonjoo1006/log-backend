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

    /** 리뷰 목록의 좋아요 수를 한 번에 조회. 좋아요가 없는 리뷰는 키가 없으므로 조회 측에서 0으로 처리한다. */
    @Transactional(readOnly = true)
    fun countByReviews(reviewIds: List<Long>): Map<Long, Long> {
        if (reviewIds.isEmpty()) return emptyMap()
        return reviewLikeRepository.countGroupByReviewIds(reviewIds)
            .associate { it[0] as Long to it[1] as Long }
    }

    /** 리뷰 목록 중 해당 유저가 좋아요한 리뷰 ID 집합. */
    @Transactional(readOnly = true)
    fun findLikedReviewIds(userId: Long, reviewIds: List<Long>): Set<Long> {
        if (reviewIds.isEmpty()) return emptySet()
        return reviewLikeRepository.findLikedReviewIds(userId, reviewIds).toSet()
    }

    @Transactional
    fun deleteByReview(reviewId: Long) {
        reviewLikeRepository.deleteByReviewId(reviewId)
    }

    /** 탈퇴 정리용. 그 유저가 누른 리뷰 좋아요를 지운다. */
    @Transactional
    fun deleteByUser(userId: Long) {
        reviewLikeRepository.deleteByUserId(userId)
    }
}