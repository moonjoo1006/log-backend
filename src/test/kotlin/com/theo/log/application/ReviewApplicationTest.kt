package com.theo.log.application

import com.theo.log.domain.common.CategoryType
import com.theo.log.domain.common.ReportStatus
import com.theo.log.domain.common.ReportTargetType
import com.theo.log.domain.jpa.entity.Content
import com.theo.log.domain.exception.BusinessException
import com.theo.log.domain.exception.ErrorCode
import com.theo.log.domain.jpa.entity.Review
import com.theo.log.domain.jpa.entity.Schedule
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
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReviewApplicationTest {

    private val reviewService = mock(ReviewService::class.java)
    private val reviewCommentService = mock(ReviewCommentService::class.java)
    private val reportService = mock(ReportService::class.java)
    private val contentService = mock(ContentService::class.java)
    private val contentQuestionService = mock(ContentQuestionService::class.java)
    private val scheduleService = mock(ScheduleService::class.java)
    private val reviewApplication = ReviewApplication(
        reviewService = reviewService,
        reviewQuoteService = mock(ReviewQuoteService::class.java),
        reviewQuestionService = mock(ReviewQuestionService::class.java),
        contentQuestionService = contentQuestionService,
        reviewAnswerService = mock(ReviewAnswerService::class.java),
        scheduleService = scheduleService,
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

    private val periodStart: LocalDateTime = LocalDateTime.of(2026, 11, 1, 0, 0)
    private val periodEnd: LocalDateTime = LocalDateTime.of(2026, 11, 30, 23, 59, 59)

    private fun givenSchedule(contentId: Long, endedAt: LocalDateTime = periodEnd) {
        val schedule = Schedule(
            content = Content(categoryType = CategoryType.BOOK, title = "사피엔스"),
            startedAt = periodStart,
            endedAt = endedAt,
        )
        given(scheduleService.findByContentId(contentId)).willReturn(schedule)
    }

    @Test
    fun `베스트 리뷰는 기간 내 좋아요가 가장 많은 리뷰이고 동점이면 모두 선정한다`() {
        givenSchedule(3L)
        given(reviewService.countLikesInPeriod(3L, periodStart, periodEnd))
            .willReturn(mapOf(12L to 1L, 11L to 3L, 10L to 3L))

        val result = reviewApplication.selectBestReviews(3L)

        assertEquals(listOf(10L, 11L), result.reviewIds)
        assertEquals(3L, result.likeCount)
        verify(reviewService).replaceBest(3L, listOf(10L, 11L))
    }

    @Test
    fun `기간 내 좋아요가 하나도 없으면 기존 베스트만 지우고 아무것도 선정하지 않는다`() {
        givenSchedule(3L)
        given(reviewService.countLikesInPeriod(3L, periodStart, periodEnd)).willReturn(emptyMap())

        val result = reviewApplication.selectBestReviews(3L)

        assertEquals(emptyList(), result.reviewIds)
        assertEquals(0L, result.likeCount)
        verify(reviewService).replaceBest(3L, emptyList())
    }

    @Test
    fun `노출 기간이 끝나지 않았으면 베스트 리뷰를 선정할 수 없다`() {
        givenSchedule(3L, endedAt = LocalDateTime.now().plusDays(1))

        val e = assertFailsWith<BusinessException> { reviewApplication.selectBestReviews(3L) }

        assertEquals(ErrorCode.SCHEDULE_NOT_ENDED, e.errorCode)
        verify(reviewService, never()).replaceBest(3L, emptyList())
    }

    @Test
    fun `베스트 공지는 리뷰마다 내가 쓴 리뷰인지 isMine 으로 알려준다`() {
        val content = mock(Content::class.java)
        given(content.id).willReturn(3L)
        given(content.title).willReturn("사피엔스")
        val schedule = mock(Schedule::class.java)
        given(schedule.content).willReturn(content)
        given(scheduleService.findLatestWithBestReview()).willReturn(schedule)
        val reviews = listOf(bestReview(id = 10L, authorId = 1L), bestReview(id = 11L, authorId = 2L))
        given(reviewService.findVisibleBestByContent(3L)).willReturn(reviews)

        val result = assertNotNull(reviewApplication.getLatestBestReviews(userId = 1L))

        assertEquals(3L, result.contentId)
        assertTrue(result.reviews.first { it.reviewId == 10L }.isMine)
        assertFalse(result.reviews.first { it.reviewId == 11L }.isMine)
    }

    @Test
    fun `베스트가 선정된 회차가 없으면 공지도 없다`() {
        assertNull(reviewApplication.getLatestBestReviews(userId = 1L))
    }

    @Test
    fun `최신 회차의 베스트가 모두 가려졌으면 공지를 띄우지 않는다`() {
        val content = mock(Content::class.java)
        given(content.id).willReturn(3L)
        val schedule = mock(Schedule::class.java)
        given(schedule.content).willReturn(content)
        given(scheduleService.findLatestWithBestReview()).willReturn(schedule)
        given(reviewService.findVisibleBestByContent(3L)).willReturn(emptyList())

        assertNull(reviewApplication.getLatestBestReviews(userId = 1L))
    }

    private fun bestReview(id: Long, authorId: Long): Review {
        val author = mock(User::class.java)
        given(author.id).willReturn(authorId)
        given(author.nickname).willReturn("작성자$authorId")
        val review = mock(Review::class.java)
        given(review.id).willReturn(id)
        given(review.user).willReturn(author)
        given(review.best).willReturn(true)
        given(review.createdAt).willReturn(LocalDateTime.now())
        return review
    }

    @Test
    fun `노출 기간이 없는 콘텐츠는 베스트 리뷰를 선정할 수 없다`() {
        val e = assertFailsWith<BusinessException> { reviewApplication.selectBestReviews(3L) }

        assertEquals(ErrorCode.SCHEDULE_NOT_FOUND, e.errorCode)
    }
}
