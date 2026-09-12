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

    /**
     * 신고 대상 작성자. 댓글은 승인 시 행이 지워져 대상에서 작성자를 되찾을 수 없으므로
     * 접수 시점에 복사해 둔다. 컬럼 추가 전에 쌓인 신고는 null이다.
     */
    @Column(name = "target_owner_id")
    val targetOwnerId: Long? = null,

    /**
     * 접수 시점의 대상 원문. 대상이 사라진 뒤에도 무엇을 왜 지웠는지 근거로 남긴다.
     * 리뷰는 수정될 수 있어 현재 원문과 다를 수 있다.
     */
    @Column(name = "target_snapshot", columnDefinition = "TEXT")
    val targetSnapshot: String? = null,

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
