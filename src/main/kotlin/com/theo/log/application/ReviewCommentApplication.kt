package com.theo.log.application

import com.theo.log.controller.request.ReviewCommentCreateRequest
import com.theo.log.controller.response.ReviewCommentLikeResponse
import com.theo.log.controller.response.ReviewCommentResponse
import org.springframework.data.domain.Page
import com.theo.log.domain.common.CommentStatus
import com.theo.log.domain.exception.BusinessException
import com.theo.log.domain.exception.ErrorCode
import com.theo.log.domain.jpa.service.ReviewCommentLikeService
import com.theo.log.domain.jpa.service.ReviewCommentService
import com.theo.log.domain.jpa.service.ReviewService
import com.theo.log.domain.jpa.service.UserService
import org.springframework.stereotype.Service

@Service
class ReviewCommentApplication(
    val reviewCommentService: ReviewCommentService,
    val reviewCommentLikeService: ReviewCommentLikeService,
    val reviewService: ReviewService,
    val userService: UserService,
) {

    fun getComments(reviewId: Long, page: Int, size: Int): Page<ReviewCommentResponse> {
        return reviewCommentService.findByReview(reviewId, page, size).map { comment ->
            ReviewCommentResponse(
                commentId = comment.id,
                reviewId = comment.reviewId,
                userId = comment.user.id,
                nickname = comment.user.nickname,
                profileImageUrl = comment.user.profileImageUrl,
                content = comment.content,
                createdAt = comment.createdAt,
            )
        }
    }

    fun createComment(reviewId: Long, userId: Long, request: ReviewCommentCreateRequest): ReviewCommentResponse {
        val user = userService.getById(userId)
        val comment = reviewCommentService.create(reviewId = reviewId, user = user, content = request.content)
        return ReviewCommentResponse(
            commentId = comment.id,
            reviewId = comment.reviewId,
            userId = comment.user.id,
            nickname = comment.user.nickname,
            profileImageUrl = comment.user.profileImageUrl,
            content = comment.content,
            createdAt = comment.createdAt,
        )
    }

    /**
     * 댓글 작성자 본인이면 삭제(DELETED), 리뷰 작성자면 자기 리뷰에서 가림(HIDDEN).
     * 둘 다 행을 남기는 소프트 처리라 신고 이력이 사라지지 않는다.
     */
    fun deleteComment(userId: Long, commentId: Long) {
        val comment = reviewCommentService.getById(commentId)
        val review = reviewService.getById(comment.reviewId)
        val status = when (userId) {
            comment.user.id -> CommentStatus.DELETED
            review.user.id -> CommentStatus.HIDDEN
            else -> throw BusinessException(ErrorCode.COMMENT_ACCESS_DENIED)
        }
        reviewCommentService.changeStatus(commentId, status)
    }

    fun toggleLike(userId: Long, commentId: Long): ReviewCommentLikeResponse {
        reviewCommentLikeService.toggle(userId, commentId)
        return ReviewCommentLikeResponse(
            liked = reviewCommentLikeService.isLiked(userId, commentId),
            likeCount = reviewCommentLikeService.countByComment(commentId),
        )
    }
}
