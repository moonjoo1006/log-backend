package com.theo.log.controller.response

import com.theo.log.domain.common.ReportReason
import com.theo.log.domain.common.ReportStatus
import com.theo.log.domain.common.ReportTargetType
import java.time.LocalDateTime

data class AdminReportListItemResponse(
    val reportId: Long,
    val targetType: ReportTargetType,
    val targetId: Long,
    val reason: ReportReason,
    val reasonDesc: String,
    val status: ReportStatus,
    val statusDesc: String,
    val reporterId: Long,
    /** 신고 대상의 현재 원문. 이미 삭제돼 대상이 없으면 null. */
    val targetContent: String?,
    /** 접수 시점에 복사해 둔 원문. 대상이 삭제된 뒤에도 남는다. 컬럼 추가 전 신고는 null. */
    val targetSnapshot: String?,
    val targetAuthorNickname: String?,
    /** 신고 대상 작성자. 대상이 삭제돼도 남는다. 컬럼 추가 전 신고는 null. */
    val targetOwnerId: Long?,
    /** 대상의 현재 상태(리뷰 ReviewStatus / 댓글 CommentStatus). 대상이 없으면 null. */
    val targetStatus: String?,
    /** 같은 대상에 쌓인 신고 수. */
    val reportCountOnTarget: Long,
    val createdAt: LocalDateTime,
    val processedAt: LocalDateTime?,
    val processMemo: String?,
)
