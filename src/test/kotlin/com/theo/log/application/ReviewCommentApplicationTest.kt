package com.theo.log.application

import com.theo.log.domain.common.CommentStatus
import com.theo.log.domain.exception.BusinessException
import com.theo.log.domain.exception.ErrorCode
import com.theo.log.domain.jpa.entity.Review
import com.theo.log.domain.jpa.entity.ReviewComment
import com.theo.log.domain.jpa.entity.User
import com.theo.log.domain.jpa.service.ReviewCommentLikeService
import com.theo.log.domain.jpa.service.ReviewCommentService
import com.theo.log.domain.jpa.service.ReviewService
import com.theo.log.domain.jpa.service.UserService
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ReviewCommentApplicationTest {

    private val reviewCommentService = mock(ReviewCommentService::class.java)
    private val reviewService = mock(ReviewService::class.java)
    private val reviewCommentApplication = ReviewCommentApplication(
        reviewCommentService = reviewCommentService,
        reviewCommentLikeService = mock(ReviewCommentLikeService::class.java),
        reviewService = reviewService,
        userService = mock(UserService::class.java),
    )

    /** 댓글 작성자 [commentOwnerId], 리뷰 작성자 [reviewOwnerId]인 댓글 20번을 준비한다. */
    private fun givenComment(commentOwnerId: Long, reviewOwnerId: Long) {
        val commentOwner = mock(User::class.java)
        given(commentOwner.id).willReturn(commentOwnerId)
        val comment = mock(ReviewComment::class.java)
        given(comment.user).willReturn(commentOwner)
        given(comment.reviewId).willReturn(10L)
        given(reviewCommentService.getById(20L)).willReturn(comment)

        val reviewOwner = mock(User::class.java)
        given(reviewOwner.id).willReturn(reviewOwnerId)
        val review = mock(Review::class.java)
        given(review.user).willReturn(reviewOwner)
        given(reviewService.getById(10L)).willReturn(review)
    }

    @Test
    fun `댓글 작성자 본인이 지우면 DELETED가 된다`() {
        givenComment(commentOwnerId = 1L, reviewOwnerId = 2L)

        reviewCommentApplication.deleteComment(userId = 1L, commentId = 20L)

        verify(reviewCommentService).changeStatus(20L, CommentStatus.DELETED)
    }

    @Test
    fun `리뷰 작성자가 지우면 자기 리뷰에서 가리는 HIDDEN이 된다`() {
        givenComment(commentOwnerId = 1L, reviewOwnerId = 2L)

        reviewCommentApplication.deleteComment(userId = 2L, commentId = 20L)

        verify(reviewCommentService).changeStatus(20L, CommentStatus.HIDDEN)
    }

    @Test
    fun `자기 리뷰에 자기가 쓴 댓글을 지우면 HIDDEN이 아니라 DELETED다`() {
        givenComment(commentOwnerId = 1L, reviewOwnerId = 1L)

        reviewCommentApplication.deleteComment(userId = 1L, commentId = 20L)

        verify(reviewCommentService).changeStatus(20L, CommentStatus.DELETED)
    }

    @Test
    fun `제3자는 댓글을 지울 수 없다`() {
        givenComment(commentOwnerId = 1L, reviewOwnerId = 2L)

        val e = assertFailsWith<BusinessException> {
            reviewCommentApplication.deleteComment(userId = 99L, commentId = 20L)
        }

        assertEquals(ErrorCode.COMMENT_ACCESS_DENIED, e.errorCode)
        verify(reviewCommentService, never()).changeStatus(20L, CommentStatus.DELETED)
        verify(reviewCommentService, never()).changeStatus(20L, CommentStatus.HIDDEN)
    }
}
