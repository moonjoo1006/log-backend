package com.theo.log.application

import com.theo.log.domain.common.CategoryType
import com.theo.log.domain.common.ReportStatus
import com.theo.log.domain.common.ReportTargetType
import com.theo.log.domain.jpa.entity.Content
import com.theo.log.domain.jpa.entity.Review
import com.theo.log.domain.jpa.entity.User
import com.theo.log.domain.jpa.entity.ContentQuestion
import com.theo.log.domain.jpa.service.ContentQuestionService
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
    private val contentService = mock(ContentService::class.java)
    private val contentQuestionService = mock(ContentQuestionService::class.java)
    private val reviewApplication = ReviewApplication(
        reviewService = reviewService,
        reviewQuoteService = mock(ReviewQuoteService::class.java),
        reviewQuestionService = mock(ReviewQuestionService::class.java),
        contentQuestionService = contentQuestionService,
        reviewAnswerService = mock(ReviewAnswerService::class.java),
        scheduleService = mock(ScheduleService::class.java),
        reviewLikeService = mock(ReviewLikeService::class.java),
        reviewCommentService = reviewCommentService,
        userService = mock(UserService::class.java),
        contentService = contentService,
        reportService = reportService,
    )

    @Test
    fun `리뷰를 삭제하면 그 리뷰에 달린 신고도 함께 지운다`() {
        val owner = mock(User::class.java)
        given(owner.id).willReturn(1L)
        val review = mock(Review::class.java)
        given(review.id).willReturn(10L)
        given(review.user).willReturn(owner)
        given(reviewService.getById(10L)).willReturn(review)

        reviewApplication.deleteReview(userId = 1L, reviewId = 10L)

        verify(reportService).deleteByTarget(ReportTargetType.REVIEW, 10L)
        // 댓글에 달린 신고는 댓글 삭제 쪽에서 처리한다
        verify(reviewCommentService).deleteByReview(10L)
    }

    @Test
    fun `유저 리뷰 일괄 삭제는 상태와 무관하게 그 유저의 리뷰를 딸린 데이터와 함께 지운다`() {
        val draft = mock(Review::class.java)
        given(draft.id).willReturn(10L)
        val published = mock(Review::class.java)
        given(published.id).willReturn(11L)
        given(reviewService.findAllByUser(1L)).willReturn(listOf(draft, published))

        reviewApplication.deleteAllByUser(1L)

        verify(reviewCommentService).deleteByReview(10L)
        verify(reviewCommentService).deleteByReview(11L)
        verify(reportService).deleteByTarget(ReportTargetType.REVIEW, 10L)
        verify(reportService).deleteByTarget(ReportTargetType.REVIEW, 11L)
        verify(reviewService).delete(draft)
        verify(reviewService).delete(published)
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

    @Test
    fun `리뷰 작성 화면은 처음 쓰는 사용자에게도 그 책의 추천 질문을 순서대로 내려준다`() {
        given(contentService.getById(3L)).willReturn(Content(categoryType = CategoryType.BOOK, title = "사피엔스"))
        given(contentQuestionService.findByContentId(3L)).willReturn(
            listOf(
                ContentQuestion(contentId = 3L, question = "인상 깊은 장면은?", sequence = 0),
                ContentQuestion(contentId = 3L, question = "누구에게 추천하나요?", sequence = 1),
            )
        )

        val page = reviewApplication.getWritePage(userId = 1L, contentId = 3L)

        assertEquals(listOf("인상 깊은 장면은?", "누구에게 추천하나요?"), page.recommendedQuestions.map { it.question })
        assertEquals(null, page.draftData)
    }
}
