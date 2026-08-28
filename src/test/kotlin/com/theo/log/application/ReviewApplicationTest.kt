package com.theo.log.application

import com.theo.log.domain.common.ReportStatus
import com.theo.log.domain.common.ReportTargetType
import com.theo.log.domain.jpa.entity.Content
import com.theo.log.domain.jpa.entity.Review
import com.theo.log.domain.jpa.entity.User
import com.theo.log.domain.jpa.service.ContentService
import com.theo.log.domain.jpa.service.ReportService
import com.theo.log.domain.jpa.service.ReviewAnswerService
import com.theo.log.domain.jpa.service.ReviewCommentService
import com.theo.log.domain.jpa.service.ReviewLikeService
import com.theo.log.domain.jpa.service.ReviewQuestionService
import com.theo.log.domain.jpa.service.ReviewQuoteService
import com.theo.log.domain.jpa.service.ReviewService
import com.theo.log.domain.jpa.service.ScheduleService
import com.theo.log.domain.jpa.service.UserService
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReviewApplicationTest {

    private val reviewService = mock(ReviewService::class.java)
    private val reviewCommentService = mock(ReviewCommentService::class.java)
    private val reportService = mock(ReportService::class.java)
    private val reviewApplication = ReviewApplication(
        reviewService = reviewService,
        reviewQuoteService = mock(ReviewQuoteService::class.java),
        reviewQuestionService = mock(ReviewQuestionService::class.java),
        reviewAnswerService = mock(ReviewAnswerService::class.java),
        scheduleService = mock(ScheduleService::class.java),
        reviewLikeService = mock(ReviewLikeService::class.java),
        reviewCommentService = reviewCommentService,
        userService = mock(UserService::class.java),
        contentService = mock(ContentService::class.java),
        reportService = reportService,
    )

    @Test
    fun `리뷰를 삭제하면 그 리뷰에 달린 신고도 함께 지운다`() {
        val owner = mock(User::class.java)
        given(owner.id).willReturn(1L)
        val review = mock(Review::class.java)
        given(review.user).willReturn(owner)
        given(reviewService.getById(10L)).willReturn(review)

        reviewApplication.deleteReview(userId = 1L, reviewId = 10L)

        verify(reportService).deleteByTarget(ReportTargetType.REVIEW, 10L)
        // 댓글에 달린 신고는 댓글 삭제 쪽에서 처리한다
        verify(reviewCommentService).deleteByReview(10L)
    }

    @Test
    fun `내 리뷰 목록은 미처리 신고가 달린 리뷰만 isReported가 true다`() {
        // 목 생성·스터빙을 willReturn 인자 안에서 하면 스터빙이 중첩돼 실패한다
        val reviews = listOf(publishedReview(10L), publishedReview(11L))
        given(reviewService.findPublishedByUser(1L)).willReturn(reviews)
        given(reportService.findReportedTargetIds(ReportTargetType.REVIEW, ReportStatus.PENDING, listOf(10L, 11L)))
            .willReturn(setOf(10L))

        val result = reviewApplication.getMyReviews(1L)

        assertTrue(result.first { it.reviewId == 10L }.isReported)
        assertFalse(result.first { it.reviewId == 11L }.isReported)
    }

    @Test
    fun `신고가 없으면 내 리뷰 목록의 isReported는 모두 false다`() {
        val reviews = listOf(publishedReview(10L))
        given(reviewService.findPublishedByUser(1L)).willReturn(reviews)
        given(reportService.findReportedTargetIds(ReportTargetType.REVIEW, ReportStatus.PENDING, listOf(10L)))
            .willReturn(emptySet())

        val result = reviewApplication.getMyReviews(1L)

        assertFalse(result.single().isReported)
    }

    @Test
    fun `남에게 보이는 유저 리뷰 목록은 신고된 리뷰를 뺀 조회를 쓴다`() {
        val reviews = listOf(publishedReview(10L))
        given(reviewService.findVisiblePublishedByUser(2L)).willReturn(reviews)

        val result = reviewApplication.getUserReviews(viewerId = 1L, targetUserId = 2L)

        assertEquals(listOf(10L), result.map { it.reviewId })
        // 신고된 리뷰까지 포함하는 본인 목록용 조회를 타면 안 된다
        verify(reviewService, never()).findPublishedByUser(2L)
    }

    private fun publishedReview(id: Long): Review {
        val content = mock(Content::class.java)
        given(content.title).willReturn("책 제목")
        val review = mock(Review::class.java)
        given(review.id).willReturn(id)
        given(review.content).willReturn(content)
        given(review.createdAt).willReturn(LocalDateTime.now())
        return review
    }
}
