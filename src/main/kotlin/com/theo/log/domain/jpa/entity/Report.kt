package com.theo.log.domain.jpa.entity

import com.theo.log.domain.common.BaseTimeEntity
import com.theo.log.domain.common.ReportReason
import com.theo.log.domain.common.ReportStatus
import com.theo.log.domain.common.ReportTargetType
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(
    name = "report",
    uniqueConstraints = [
        UniqueConstraint(
            name = "uq_report_reporter_target",
            columnNames = ["reporter_id", "target_type", "target_id"],
        ),
    ],
    // uq_report_reporter_target은 선두가 reporter_id라 대상 기준 조회(특정 리뷰/댓글의 신고)에서 못 탄다
    indexes = [
        Index(name = "idx_report_target", columnList = "target_type, target_id"),
        Index(name = "idx_report_status", columnList = "status"),
    ],
)
class Report(
    @Column(name = "reporter_id", nullable = false)
    val reporterId: Long,

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, length = 16)
    val targetType: ReportTargetType,

    @Column(name = "target_id", nullable = false)
    val targetId: Long,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    val reason: ReportReason,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    var status: ReportStatus = ReportStatus.PENDING,

    @Column(name = "processed_by")
    var processedBy: Long? = null,

    var processedAt: LocalDateTime? = null,

    @Column(length = 500)
    var processMemo: String? = null,

) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    /**
     * 운영자 판정을 기록한다. 마지막 판정만 남으므로 번복하면 이전 기록은 덮어써진다.
     * processedBy는 어드민 인증이 없어 당분간 null이다.
     */
    fun process(status: ReportStatus, processedBy: Long?, memo: String?) {
        this.status = status
        this.processedBy = processedBy
        this.processedAt = LocalDateTime.now()
        this.processMemo = memo
    }
}
