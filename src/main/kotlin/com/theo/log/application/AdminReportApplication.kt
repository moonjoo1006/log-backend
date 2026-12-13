package com.theo.log.application

import com.theo.log.controller.response.AdminReportListItemResponse
import com.theo.log.domain.common.ReportStatus
import com.theo.log.domain.common.ReportTargetType
import com.theo.log.domain.common.ReviewStatus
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
import org.springframework.data.domain.Page
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 어드민 신고 처리. 승인하면 대상을 BLOCKED로 바꿔 앱에서 가린다(하드 딜리트 아님).
 * 판정을 번복할 수 있어야 하고, 반복 위반자 추적에 원문이 필요하기 때문이다.
 *
 * processedBy는 어드민 인증이 없어 당분간 null이다.
 */
@Service
class AdminReportApplication(
    val reportService: ReportService,
    val reviewService: ReviewService,
    val reviewCommentService: ReviewCommentService,
    val userService: UserService,
) {

    @Transactional(readOnly = true)
    fun getReports(status: ReportStatus?, page: Int, size: Int): Page<AdminReportListItemResponse> {
        val reports = reportService.findAll(status, page, size)
        val targets = loadTargets(reports.content)
        val counts = countByTargets(reports.content)
        return reports.map { toResponse(it, targets, counts) }
    }

    /**
     * 승인 — 대상을 가리고, 같은 대상에 쌓인 다른 미처리 신고까지 한 번에 승인 처리한다.
     * 같은 대상에 신고가 5건이면 5번 누르게 하는 편이 실수를 부른다.
     */
    @Transactional
    fun accept(reportId: Long, memo: String?) {
        val report = reportService.getById(reportId)
        when (report.targetType) {
            ReportTargetType.REVIEW ->
                reviewService.getById(report.targetId).changeStatus(ReviewStatus.BLOCKED)

            // 댓글은 가리지 않고 지운다. 판정 근거는 신고 행의 원문 스냅샷에 남는다.
            ReportTargetType.COMMENT ->
                reviewCommentService.deleteById(report.targetId)

            // 회원 신고는 기록만 남긴다. 제재는 운영자가 별도로 판단한다.
            ReportTargetType.USER -> Unit
        }
        processTogether(report, ReportStatus.PENDING, ReportStatus.ACCEPTED, memo)
    }

    /** 반려 — 대상은 그대로 두고 이 신고만 처리 완료로 남긴다. */
    @Transactional
    fun reject(reportId: Long, memo: String?) {
        reportService.getById(reportId).process(ReportStatus.REJECTED, null, memo)
    }

    /**
     * 승인 번복 — 가려진 대상을 되돌리고 그 대상의 승인 건들을 반려로 바꾼다.
     * 리뷰만 지원한다. 댓글은 어드민 화면에 복구 수단을 두지 않기로 했다.
     */
    @Transactional
    fun restore(reportId: Long, memo: String?) {
        val report = reportService.getById(reportId)
        if (report.targetType != ReportTargetType.REVIEW) {
            throw BusinessException(ErrorCode.RESTORE_NOT_ALLOWED)
        }
        // 신고 대상은 공개된 리뷰뿐이라 복구 상태는 PUBLISHED로 단정할 수 있다
        reviewService.getById(report.targetId).changeStatus(ReviewStatus.PUBLISHED)
        processTogether(report, ReportStatus.ACCEPTED, ReportStatus.REJECTED, memo)
    }

    /**
     * 같은 대상에 걸린 [from] 상태 신고를 모두 [to]로 바꾼다. 처리 대상 신고 자신도 포함한다.
     * 한 트랜잭션 안에서 같은 행은 같은 인스턴스이므로 참조 비교로 중복 처리를 걸러낸다.
     */
    private fun processTogether(report: Report, from: ReportStatus, to: ReportStatus, memo: String?) {
        val siblings = reportService.findByTargetAndStatus(report.targetType, report.targetId, from)
        siblings.forEach { it.process(to, null, memo) }
        if (siblings.none { it === report }) {
            report.process(to, null, memo)
        }
    }

    private fun loadTargets(reports: List<Report>): Map<Pair<ReportTargetType, Long>, Any> {
        val idsByType = reports.groupBy({ it.targetType }, { it.targetId })
        val reviews = reviewService.findAllByIds(idsByType[ReportTargetType.REVIEW].orEmpty().distinct())
        val comments = reviewCommentService.findAllByIds(idsByType[ReportTargetType.COMMENT].orEmpty().distinct())
        val users = userService.findAllByIds(idsByType[ReportTargetType.USER].orEmpty().distinct())
        return buildMap {
            reviews.forEach { put(ReportTargetType.REVIEW to it.id, it) }
            comments.forEach { put(ReportTargetType.COMMENT to it.id, it) }
            users.forEach { put(ReportTargetType.USER to it.id, it) }
        }
    }

    /** 대상별 신고 수를 페이지 단위로 한 번에 집계한다(행마다 조회하면 N+1이 된다). */
    private fun countByTargets(reports: List<Report>): Map<Pair<ReportTargetType, Long>, Long> {
        val idsByType = reports.groupBy({ it.targetType }, { it.targetId })
        return buildMap {
            idsByType.forEach { (type, ids) ->
                reportService.countByTargets(type, ids.distinct())
                    .forEach { (targetId, count) -> put(type to targetId, count) }
            }
        }
    }

    private fun toResponse(
        report: Report,
        targets: Map<Pair<ReportTargetType, Long>, Any>,
        counts: Map<Pair<ReportTargetType, Long>, Long>,
    ): AdminReportListItemResponse {
        val target = targets[report.targetType to report.targetId]

        return AdminReportListItemResponse(
            reportId = report.id,
            targetType = report.targetType,
            targetId = report.targetId,
            reason = report.reason,
            reasonDesc = report.reason.desc,
            status = report.status,
            statusDesc = report.status.desc,
            reporterId = report.reporterId,
            targetContent = when (target) {
                is Review -> target.shortComment ?: target.comment
                is ReviewComment -> target.content
                is User -> target.nickname
                else -> null
            },
            targetSnapshot = report.targetSnapshot,
            targetOwnerId = report.targetOwnerId,
            targetAuthorNickname = when (target) {
                is Review -> target.user.nickname
                is ReviewComment -> target.user.nickname
                is User -> target.nickname
                else -> null
            },
            targetStatus = when (target) {
                is Review -> target.status.name
                is ReviewComment -> target.status.name
                is User -> target.status.name
                else -> null
            },
            reportCountOnTarget = counts[report.targetType to report.targetId] ?: 0L,
            createdAt = report.createdAt,
            processedAt = report.processedAt,
            processMemo = report.processMemo,
        )
    }
}
