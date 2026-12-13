package com.theo.log.application

import com.theo.log.controller.request.ReportCreateRequest
import com.theo.log.domain.common.ReportReason
import com.theo.log.domain.common.ReportTargetType
import com.theo.log.domain.exception.BusinessException
import com.theo.log.domain.exception.ErrorCode
import com.theo.log.domain.jpa.entity.Report
import com.theo.log.domain.jpa.entity.Review
import com.theo.log.domain.jpa.entity.ReviewComment
import com.theo.log.domain.jpa.entity.User
import com.theo.log.domain.jpa.service.ReportService
import com.theo.log.domain.jpa.service.ReviewCommentService
import com.theo.log.domain.jpa.service.ReviewService
import com.theo.log.domain.jpa.service.UserService
import com.theo.log.domain.common.UserStatus
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito
import org.mockito.Mockito.mock
import org.mockito.Mockito.verifyNoInteractions
import org.springframework.dao.DataIntegrityViolationException
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull

class ReportApplicationTest {

    private val reportService = mock(ReportService::class.java)
    private val reviewService = mock(ReviewService::class.java)
    private val reviewCommentService = mock(ReviewCommentService::class.java)
    private val userService = mock(UserService::class.java)
    private val reportApplication = ReportApplication(reportService, reviewService, reviewCommentService, userService)

    private val reporterId = 1L
    private val request = ReportCreateRequest(reason = ReportReason.SPAM)

    /** 저장된 Report를 꺼내보기 위해 create 호출 인자를 잡아둔다. */
    private fun givenSavedReport(): () -> Report? {
        var saved: Report? = null
        given(reportService.create(anyReport())).willAnswer { invocation ->
            saved = invocation.getArgument<Report>(0)
            saved
        }
        return { saved }
    }

    private fun givenReview(
        ownerId: Long,
        reviewId: Long = 10L,
        shortComment: String? = "한줄평",
        comment: String? = "본문",
    ) {
        val owner = mock(User::class.java)
        given(owner.id).willReturn(ownerId)
        val review = mock(Review::class.java)
        given(review.user).willReturn(owner)
        given(review.shortComment).willReturn(shortComment)
        given(review.comment).willReturn(comment)
        given(reviewService.getById(reviewId)).willReturn(review)
    }

    private fun givenComment(ownerId: Long, commentId: Long = 20L) {
        val owner = mock(User::class.java)
        given(owner.id).willReturn(ownerId)
        val comment = mock(ReviewComment::class.java)
        given(comment.user).willReturn(owner)
        given(comment.content).willReturn("광고성 댓글입니다")
        given(reviewCommentService.getById(commentId)).willReturn(comment)
    }

    @Test
    fun `리뷰를 신고하면 REVIEW 타입으로 저장된다`() {
        givenReview(ownerId = 2L)
        val saved = givenSavedReport()

        reportApplication.reportReview(10L, reporterId, request)

        val report = assertNotNull(saved())
        assertEquals(reporterId, report.reporterId)
        assertEquals(ReportTargetType.REVIEW, report.targetType)
        assertEquals(10L, report.targetId)
        assertEquals(ReportReason.SPAM, report.reason)
    }

    @Test
    fun `댓글을 신고하면 COMMENT 타입으로 저장된다`() {
        givenComment(ownerId = 2L)
        val saved = givenSavedReport()

        reportApplication.reportComment(20L, reporterId, request)

        val report = assertNotNull(saved())
        assertEquals(ReportTargetType.COMMENT, report.targetType)
        assertEquals(20L, report.targetId)
    }

    @Test
    fun `댓글 신고는 작성자와 원문을 함께 남긴다`() {
        givenComment(ownerId = 2L)
        val saved = givenSavedReport()

        reportApplication.reportComment(20L, reporterId, request)

        val report = assertNotNull(saved())
        // 승인으로 댓글이 지워져도 이 둘로 판정 근거와 작성자를 되짚을 수 있다
        assertEquals(2L, report.targetOwnerId)
        assertEquals("광고성 댓글입니다", report.targetSnapshot)
    }

    @Test
    fun `리뷰 신고의 원문 스냅샷은 한줄평을 우선하고 없으면 본문을 쓴다`() {
        givenReview(ownerId = 2L, shortComment = null, comment = "본문만 있는 리뷰")
        val saved = givenSavedReport()

        reportApplication.reportReview(10L, reporterId, request)

        assertEquals("본문만 있는 리뷰", assertNotNull(saved()).targetSnapshot)
    }

    @Test
    fun `본인이 작성한 리뷰는 신고할 수 없다`() {
        givenReview(ownerId = reporterId)

        val e = assertFailsWith<BusinessException> { reportApplication.reportReview(10L, reporterId, request) }

        assertEquals(ErrorCode.SELF_REPORT_NOT_ALLOWED, e.errorCode)
        // 중복 검사·저장까지 가지 않는다
        verifyNoInteractions(reportService)
    }

    @Test
    fun `본인이 작성한 댓글은 신고할 수 없다`() {
        givenComment(ownerId = reporterId)

        val e = assertFailsWith<BusinessException> { reportApplication.reportComment(20L, reporterId, request) }

        assertEquals(ErrorCode.SELF_REPORT_NOT_ALLOWED, e.errorCode)
        verifyNoInteractions(reportService)
    }

    @Test
    fun `선검사를 통과해도 UNIQUE 위반이 나면 중복 신고로 응답한다`() {
        givenReview(ownerId = 2L)
        given(reportService.create(anyReport())).willThrow(DataIntegrityViolationException("uq_report_reporter_target"))

        val e = assertFailsWith<BusinessException> { reportApplication.reportReview(10L, reporterId, request) }

        assertEquals(ErrorCode.DUPLICATE_REPORT, e.errorCode)
    }

    @Test
    fun `이미 신고한 대상은 다시 신고할 수 없다`() {
        givenReview(ownerId = 2L)
        given(reportService.existsReport(reporterId, ReportTargetType.REVIEW, 10L)).willReturn(true)

        val e = assertFailsWith<BusinessException> { reportApplication.reportReview(10L, reporterId, request) }

        assertEquals(ErrorCode.DUPLICATE_REPORT, e.errorCode)
    }

    private fun givenUser(
        userId: Long,
        status: UserStatus = UserStatus.JOIN,
        profileImageUrl: String? = "https://example.com/p.jpg",
    ) {
        val user = mock(User::class.java)
        given(user.id).willReturn(userId)
        given(user.nickname).willReturn("문제닉네임")
        given(user.status).willReturn(status)
        given(user.profileImageUrl).willReturn(profileImageUrl)
        given(userService.getById(userId)).willReturn(user)
    }

    @Test
    fun `회원을 신고하면 USER 타입으로 닉네임·프로필 스냅샷과 함께 저장된다`() {
        givenUser(userId = 30L)
        val saved = givenSavedReport()

        reportApplication.reportUser(30L, reporterId, request)

        val report = assertNotNull(saved())
        assertEquals(ReportTargetType.USER, report.targetType)
        assertEquals(30L, report.targetId)
        assertEquals(30L, report.targetOwnerId)
        // 탈퇴하면 닉네임·프로필이 마스킹되므로 접수 시점 값을 남긴다
        assertEquals("닉네임: 문제닉네임\n프로필 이미지: https://example.com/p.jpg", report.targetSnapshot)
    }

    @Test
    fun `프로필 이미지가 없으면 스냅샷에 닉네임만 남는다`() {
        givenUser(userId = 30L, profileImageUrl = null)
        val saved = givenSavedReport()

        reportApplication.reportUser(30L, reporterId, request)

        assertEquals("닉네임: 문제닉네임", assertNotNull(saved()).targetSnapshot)
    }

    @Test
    fun `본인은 신고할 수 없다`() {
        givenUser(userId = reporterId)

        val e = assertFailsWith<BusinessException> { reportApplication.reportUser(reporterId, reporterId, request) }

        assertEquals(ErrorCode.SELF_REPORT_NOT_ALLOWED, e.errorCode)
        verifyNoInteractions(reportService)
    }

    @Test
    fun `탈퇴한 회원은 신고할 수 없다`() {
        givenUser(userId = 30L, status = UserStatus.WITHDRAW)

        val e = assertFailsWith<BusinessException> { reportApplication.reportUser(30L, reporterId, request) }

        assertEquals(ErrorCode.ALREADY_WITHDRAWN, e.errorCode)
        verifyNoInteractions(reportService)
    }

    @Test
    fun `이미 신고한 회원은 다시 신고할 수 없다`() {
        givenUser(userId = 30L)
        given(reportService.existsReport(reporterId, ReportTargetType.USER, 30L)).willReturn(true)

        val e = assertFailsWith<BusinessException> { reportApplication.reportUser(30L, reporterId, request) }

        assertEquals(ErrorCode.DUPLICATE_REPORT, e.errorCode)
    }

    /**
     * Mockito의 any() 매처는 null을 돌려줘 Kotlin 비널 파라미터에 넣을 수 없다.
     * 매처만 등록하고 값은 더미를 반환한다.
     */
    private fun anyReport(): Report {
        Mockito.any(Report::class.java)
        return Report(
            reporterId = 0L,
            targetType = ReportTargetType.REVIEW,
            targetId = 0L,
            reason = ReportReason.ETC,
        )
    }
}
