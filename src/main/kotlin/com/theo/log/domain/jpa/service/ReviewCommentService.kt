package com.theo.log.domain.jpa.service

import com.theo.log.domain.common.CommentStatus
import com.theo.log.domain.common.ReportTargetType
import com.theo.log.domain.jpa.entity.ReviewComment
import com.theo.log.domain.jpa.entity.User
import com.theo.log.domain.jpa.repository.ReviewCommentRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ReviewCommentService(
    val reviewCommentRepository: ReviewCommentRepository,
    val reviewCommentLikeService: ReviewCommentLikeService,
    val reportService: ReportService,
) {

    @Transactional(readOnly = true)
    fun countByReview(reviewId: Long): Long {
        return reviewCommentRepository.countByReviewIdAndStatus(reviewId)
    }

    /** 리뷰 목록의 댓글 수를 한 번에 조회. 댓글이 없는 리뷰는 키가 없으므로 조회 측에서 0으로 처리한다. */
    @Transactional(readOnly = true)
    fun countByReviews(reviewIds: List<Long>): Map<Long, Long> {
        if (reviewIds.isEmpty()) return emptyMap()
        return reviewCommentRepository.countGroupByReviewIds(reviewIds)
            .associate { it[0] as Long to it[1] as Long }
    }

    @Transactional(readOnly = true)
    fun countByContent(contentId: Long): Long {
        return reviewCommentRepository.countByContentId(contentId)
    }

    @Transactional(readOnly = true)
    fun findByReview(reviewId: Long, page: Int, size: Int): Page<ReviewComment> {
        return reviewCommentRepository.findByReviewIdAndStatus(
            reviewId = reviewId,
            pageable = PageRequest.of(page, size, Sort.by("id").descending()),
        )
    }

    @Transactional(readOnly = true)
    fun getById(commentId: Long): ReviewComment {
        return reviewCommentRepository.findById(commentId)
            .orElseThrow { NoSuchElementException("존재하지 않는 댓글입니다.") }
    }

    /** 어드민 조회용. 상태와 무관하게 ID로 직접 찾는다. 없는 ID는 결과에서 빠진다. */
    @Transactional(readOnly = true)
    fun findAllByIds(ids: List<Long>): List<ReviewComment> {
        if (ids.isEmpty()) return emptyList()
        return reviewCommentRepository.findAllById(ids)
    }

    @Transactional
    fun create(reviewId: Long, user: User, content: String): ReviewComment {
        return reviewCommentRepository.save(
            ReviewComment(reviewId = reviewId, user = user, content = content)
        )
    }

    /**
     * 소프트 삭제. 행을 남겨 신고 이력과 판정 근거를 보존한다.
     * 조회 쿼리가 ACTIVE만 통과시키므로 상태를 바꾸는 것만으로 앱에서 사라진다.
     */
    @Transactional
    fun changeStatus(commentId: Long, status: CommentStatus) {
        getById(commentId).changeStatus(status)
    }

    /**
     * 신고 승인으로 완전히 지운다. 좋아요는 소프트 참조라 DB가 정리해주지 않아 먼저 치운다.
     * 신고 행은 남긴다 — 처리 이력과 판정 근거(원문 스냅샷)가 사라지면 안 된다.
     */
    @Transactional
    fun deleteById(commentId: Long) {
        val comment = getById(commentId)
        reviewCommentLikeService.deleteByComments(listOf(commentId))
        reviewCommentRepository.delete(comment)
    }

    @Transactional
    fun deleteByReview(reviewId: Long) {
        val commentIds = reviewCommentRepository.findByReviewId(reviewId).map { it.id }
        reviewCommentLikeService.deleteByComments(commentIds)
        reportService.deleteByTargets(ReportTargetType.COMMENT, commentIds)
        reviewCommentRepository.deleteByReviewId(reviewId)
    }

    /** 탈퇴 정리용. 그 유저가 쓴 댓글을 좋아요·신고와 함께 지운다. */
    @Transactional
    fun deleteByUser(userId: Long) {
        val comments = reviewCommentRepository.findByUser_Id(userId)
        if (comments.isEmpty()) return
        val commentIds = comments.map { it.id }
        reviewCommentLikeService.deleteByComments(commentIds)
        reportService.deleteByTargets(ReportTargetType.COMMENT, commentIds)
        reviewCommentRepository.deleteAll(comments)
    }
}