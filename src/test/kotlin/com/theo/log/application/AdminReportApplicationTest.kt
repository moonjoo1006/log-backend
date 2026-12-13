package com.theo.log.application

import com.theo.log.domain.common.ReportReason
import com.theo.log.domain.common.ReportStatus
import com.theo.log.domain.common.ReportTargetType
import com.theo.log.domain.common.ReviewStatus
import com.theo.log.domain.exception.BusinessException
import com.theo.log.domain.exception.ErrorCode
import com.theo.log.domain.jpa.entity.Report
import com.theo.log.domain.jpa.entity.Review
import com.theo.log.domain.jpa.service.ReportService
import com.theo.log.domain.jpa.service.ReviewCommentService
import com.theo.log.domain.jpa.service.ReviewService
import com.theo.log.domain.jpa.service.UserService
import org.mockito.Mockito.verifyNoInteractions
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class AdminReportApplicationTest {

    private val reportService = mock(ReportService::class.java)
    private val reviewService = mock(ReviewService::class.java)
    private val reviewCommentService = mock(ReviewCommentService::class.java)
    private val userService = mock(UserService::class.java)
    private val adminReportApplication =
        AdminReportApplication(reportService, reviewService, reviewCommentService, userService)

    private fun report(targetType: ReportTargetType, targetId: Long) = Report(
        reporterId = 1L,
        targetType = targetType,
        targetId = targetId,
        reason = ReportReason.SPAM,
    )

    @Test
    fun `리뷰 신고를 승인하면 리뷰가 BLOCKED가 된다`() {
        val target = report(ReportTargetType.REVIEW, 10L)
        given(reportService.getById(1L)).willReturn(target)
        val review = mock(Review::class.java)
        given(reviewService.getById(10L)).willReturn(review)

        adminReportApplication.accept(1L, "욕설")

        verify(review).changeStatus(ReviewStatus.BLOCKED)
        assertEquals(ReportStatus.ACCEPTED, target.status)
        assertEquals("욕설", target.processMemo)
    }

    @Test
    fun `댓글 신고를 승인하면 댓글을 지우고 신고 행은 남긴다`() {
        val target = report(ReportTargetType.COMMENT, 20L)
        given(reportService.getById(1L)).willReturn(target)

        adminReportApplication.accept(1L, "광고")

        verify(reviewCommentService).deleteById(20L)
        assertEquals(ReportStatus.ACCEPTED, target.status)
        // 신고 행까지 지우면 판정 근거와 원문 스냅샷이 사라진다
        verify(reportService, org.mockito.Mockito.never())
            .deleteByTarget(ReportTargetType.COMMENT, 20L)
    }

    @Test
    fun `승인하면 같은 대상의 다른 미처리 신고도 함께 승인된다`() {
        val target = report(ReportTargetType.REVIEW, 10L)
        val sibling = report(ReportTargetType.REVIEW, 10L)
        given(reportService.getById(1L)).willReturn(target)
        given(reviewService.getById(10L)).willReturn(mock(Review::class.java))
        given(reportService.findByTargetAndStatus(ReportTargetType.REVIEW, 10L, ReportStatus.PENDING))
            .willReturn(listOf(sibling))

        adminReportApplication.accept(1L, "도배")

        assertEquals(ReportStatus.ACCEPTED, target.status)
        assertEquals(ReportStatus.ACCEPTED, sibling.status)
    }

    @Test
    fun `반려하면 대상은 그대로 두고 신고만 REJECTED가 된다`() {
        val target = report(ReportTargetType.REVIEW, 10L)
        given(reportService.getById(1L)).willReturn(target)

        adminReportApplication.reject(1L, "위반 아님")

        assertEquals(ReportStatus.REJECTED, target.status)
        assertEquals("위반 아님", target.processMemo)
        // 대상 조회조차 하지 않는다
        verify(reviewService, org.mockito.Mockito.never()).getById(10L)
    }

    @Test
    fun `승인을 번복하면 리뷰가 다시 PUBLISHED가 된다`() {
        val target = report(ReportTargetType.REVIEW, 10L)
        target.process(ReportStatus.ACCEPTED, null, "오판")
        given(reportService.getById(1L)).willReturn(target)
        val review = mock(Review::class.java)
        given(reviewService.getById(10L)).willReturn(review)

        adminReportApplication.restore(1L, "오판이라 복구")

        verify(review).changeStatus(ReviewStatus.PUBLISHED)
        assertEquals(ReportStatus.REJECTED, target.status)
    }

    @Test
    fun `회원 신고를 승인하면 기록만 남고 회원에게는 아무 조치도 하지 않는다`() {
        val target = report(ReportTargetType.USER, 30L)
        given(reportService.getById(1L)).willReturn(target)

        adminReportApplication.accept(1L, "부적절한 닉네임")

        assertEquals(ReportStatus.ACCEPTED, target.status)
        assertEquals("부적절한 닉네임", target.processMemo)
        verifyNoInteractions(userService, reviewService, reviewCommentService)
    }

    @Test
    fun `회원 신고는 복구 대상이 아니다`() {
        given(reportService.getById(1L)).willReturn(report(ReportTargetType.USER, 30L))

        val e = assertFailsWith<BusinessException> { adminReportApplication.restore(1L, null) }

        assertEquals(ErrorCode.RESTORE_NOT_ALLOWED, e.errorCode)
    }

    @Test
    fun `댓글은 복구할 수 없다`() {
        given(reportService.getById(1L)).willReturn(report(ReportTargetType.COMMENT, 20L))

        val e = assertFailsWith<BusinessException> { adminReportApplication.restore(1L, null) }

        assertEquals(ErrorCode.RESTORE_NOT_ALLOWED, e.errorCode)
    }
}
