package com.theo.log.application

import com.theo.log.controller.request.ReportCreateRequest
import com.theo.log.controller.response.ReportCreateResponse
import com.theo.log.domain.common.ReportReason
import com.theo.log.domain.common.ReportTargetType
import com.theo.log.domain.exception.BusinessException
import com.theo.log.domain.exception.ErrorCode
import com.theo.log.domain.jpa.entity.Report
import com.theo.log.domain.jpa.service.ReportService
import com.theo.log.domain.jpa.service.ReviewCommentService
import com.theo.log.domain.jpa.service.ReviewService
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.stereotype.Service

@Service
class ReportApplication(
    val reportService: ReportService,
    val reviewService: ReviewService,
    val reviewCommentService: ReviewCommentService,
) {

    fun reportReview(reviewId: Long, reporterId: Long, request: ReportCreateRequest): ReportCreateResponse {
        // report는 소프트 참조라 DB가 대상 존재를 막지 못한다. 조회로 검증한다.
        val review = reviewService.getById(reviewId)
        return create(
            reporterId, ReportTargetType.REVIEW, reviewId, review.user.id, request.reason,
            snapshot = review.shortComment ?: review.comment,
        )
    }

    fun reportComment(commentId: Long, reporterId: Long, request: ReportCreateRequest): ReportCreateResponse {
        val comment = reviewCommentService.getById(commentId)
        return create(
            reporterId, ReportTargetType.COMMENT, commentId, comment.user.id, request.reason,
            snapshot = comment.content,
        )
    }

    /**
     * 대상 작성자와 원문을 접수 시점에 복사해 둔다. 승인으로 댓글이 지워지면
     * 대상에서 되찾을 수 없어 판정 근거와 반복 위반자 추적이 끊기기 때문이다.
     */
    private fun create(
        reporterId: Long,
        targetType: ReportTargetType,
        targetId: Long,
        targetOwnerId: Long,
        reason: ReportReason,
        snapshot: String?,
    ): ReportCreateResponse {
        if (targetOwnerId == reporterId) {
            throw BusinessException(ErrorCode.SELF_REPORT_NOT_ALLOWED)
        }
        if (reportService.existsReport(reporterId, targetType, targetId)) {
            throw BusinessException(ErrorCode.DUPLICATE_REPORT)
        }
        val report = try {
            reportService.create(
                Report(
                    reporterId = reporterId,
                    targetType = targetType,
                    targetId = targetId,
                    targetOwnerId = targetOwnerId,
                    targetSnapshot = snapshot,
                    reason = reason,
                ),
            )
        } catch (e: DataIntegrityViolationException) {
            // 선검사와 INSERT 사이의 경쟁(신고 버튼 연타 등). report의 유일한 제약이
            // uq_report_reporter_target이므로 이 위반은 중복 신고로 단정할 수 있다.
            throw BusinessException(ErrorCode.DUPLICATE_REPORT)
        }
        return ReportCreateResponse(report.id)
    }
}
