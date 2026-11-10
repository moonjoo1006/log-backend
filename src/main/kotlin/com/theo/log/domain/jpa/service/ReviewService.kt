package com.theo.log.domain.jpa.service

import com.theo.log.domain.common.ReviewStatus
import com.theo.log.domain.jpa.entity.Review
import com.theo.log.domain.jpa.repository.ReviewRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ReviewService(val reviewRepository: ReviewRepository) {

    /** 어드민 집계용. 신고 여부와 무관한 전체 수. */
    @Transactional(readOnly = true)
    fun countByContent(contentId: Long): Long {
        return reviewRepository.countByContentIdAndStatus(contentId, ReviewStatus.PUBLISHED)
    }

    /** 사용자 화면 집계용. 목록에서 빠지는 신고된 리뷰를 수에서도 뺀다. */
    @Transactional(readOnly = true)
    fun countVisibleByContent(contentId: Long): Long {
        return reviewRepository.countVisibleByContentIdAndStatus(contentId, ReviewStatus.PUBLISHED)
    }

    /** 작성 완료(PUBLISHED) 리뷰만 평균에 넣는다. 임시저장·삭제·신고로 가린 리뷰는 뺀다. */
    @Transactional(readOnly = true)
    fun averageRatingByContent(contentId: Long): Double? {
        return reviewRepository.averageRatingByContentId(contentId, ReviewStatus.PUBLISHED)
    }

    /** 탈퇴 정리용. 상태와 무관하게 그 유저의 리뷰 전부. */
    @Transactional(readOnly = true)
    fun findAllByUser(userId: Long): List<Review> {
        return reviewRepository.findByUser_Id(userId)
    }

    @Transactional(readOnly = true)
    fun findDraftsByUser(userId: Long): List<Review> {
        return reviewRepository.findByUserIdAndStatus(userId, ReviewStatus.DRAFT)
    }

    /** 본인 목록용. 신고된 리뷰도 작성자에게는 보여준다. */
    @Transactional(readOnly = true)
    fun findPublishedByUser(userId: Long): List<Review> {
        return reviewRepository.findByUserIdAndStatus(userId, ReviewStatus.PUBLISHED)
    }

    /** 남에게 보이는 특정 유저의 리뷰 목록. 신고된 리뷰는 뺀다. */
    @Transactional(readOnly = true)
    fun findVisiblePublishedByUser(userId: Long): List<Review> {
        return reviewRepository.findVisibleByUserIdAndStatus(userId, ReviewStatus.PUBLISHED)
    }

    @Transactional(readOnly = true)
    fun findActiveReview(userId: Long, contentId: Long): Review? {
        return reviewRepository.findByUser_IdAndContent_IdAndStatusIn(
            userId, contentId, listOf(ReviewStatus.PUBLISHED, ReviewStatus.DRAFT)
        )
    }

    @Transactional(readOnly = true)
    fun getById(id: Long): Review {
        return reviewRepository.findById(id).orElseThrow { NoSuchElementException("존재하지 않는 리뷰입니다.") }
    }

    /** 어드민 조회용. 상태와 무관하게 ID로 직접 찾는다. 없는 ID는 결과에서 빠진다. */
    @Transactional(readOnly = true)
    fun findAllByIds(ids: List<Long>): List<Review> {
        if (ids.isEmpty()) return emptyList()
        return reviewRepository.findAllById(ids)
    }

    @Transactional
    fun create(review: Review): Review {
        return reviewRepository.save(review)
    }

    @Transactional
    fun delete(review: Review) {
        reviewRepository.delete(review)
    }

    @Transactional(readOnly = true)
    fun findByContent(contentId: Long, page: Int, size: Int): Page<Review> {
        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"))
        return reviewRepository.findByContentIdAndStatus(contentId, pageable = pageable)
    }
}
