package com.theo.log.domain.jpa.service

import com.theo.log.domain.common.CommentStatus
import com.theo.log.domain.common.ReportTargetType
import com.theo.log.domain.jpa.entity.ReviewComment
import com.theo.log.domain.jpa.repository.ReviewCommentRepository
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import kotlin.test.assertEquals

class ReviewCommentServiceTest {

    private val reviewCommentRepository = mock(ReviewCommentRepository::class.java)
    private val reviewCommentLikeService = mock(ReviewCommentLikeService::class.java)
    private val reportService = mock(ReportService::class.java)
    private val reviewCommentService =
        ReviewCommentService(reviewCommentRepository, reviewCommentLikeService, reportService)

    @Test
    fun `countByReviews는 ACTIVE 댓글 수를 reviewId 기준 Map으로 변환한다`() {
        given(reviewCommentRepository.countGroupByReviewIds(listOf(1L, 2L), CommentStatus.ACTIVE))
            .willReturn(listOf(arrayOf<Any>(2L, 4L)))

        val result = reviewCommentService.countByReviews(listOf(1L, 2L))

        // 댓글이 0인 리뷰 1은 결과에 없다
        assertEquals(mapOf(2L to 4L), result)
    }

    @Test
    fun `countByReviews는 reviewIds가 비면 쿼리 없이 빈 Map을 반환한다`() {
        assertEquals(emptyMap(), reviewCommentService.countByReviews(emptyList()))
        verifyNoInteractions(reviewCommentRepository)
    }

    @Test
    fun `댓글 삭제는 행을 지우지 않고 상태만 바꾼다`() {
        val comment = mock(ReviewComment::class.java)
        given(reviewCommentRepository.findById(5L)).willReturn(java.util.Optional.of(comment))

        reviewCommentService.changeStatus(5L, CommentStatus.DELETED)

        verify(comment).changeStatus(CommentStatus.DELETED)
        // 행이 남으므로 신고 이력을 지울 이유가 없다
        verifyNoInteractions(reportService)
    }

    @Test
    fun `리뷰의 댓글을 일괄 삭제하면 해당 댓글들의 신고도 함께 지운다`() {
        val comment = mock(ReviewComment::class.java)
        given(comment.id).willReturn(5L)
        given(reviewCommentRepository.findByReviewId(1L)).willReturn(listOf(comment))

        reviewCommentService.deleteByReview(1L)

        verify(reportService).deleteByTargets(ReportTargetType.COMMENT, listOf(5L))
    }

    @Test
    fun `유저가 쓴 댓글을 지우면 그 댓글의 좋아요와 신고도 함께 지운다`() {
        val comment = mock(ReviewComment::class.java)
        given(comment.id).willReturn(7L)
        val comments = listOf(comment)
        given(reviewCommentRepository.findByUser_Id(1L)).willReturn(comments)

        reviewCommentService.deleteByUser(1L)

        verify(reviewCommentLikeService).deleteByComments(listOf(7L))
        verify(reportService).deleteByTargets(ReportTargetType.COMMENT, listOf(7L))
        verify(reviewCommentRepository).deleteAll(comments)
    }

    @Test
    fun `유저가 쓴 댓글이 없으면 아무것도 지우지 않는다`() {
        given(reviewCommentRepository.findByUser_Id(1L)).willReturn(emptyList())

        reviewCommentService.deleteByUser(1L)

        verifyNoInteractions(reviewCommentLikeService, reportService)
    }
}
