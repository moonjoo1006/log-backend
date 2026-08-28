package com.theo.log.domain.jpa.repository

import com.theo.log.domain.common.ReportStatus
import com.theo.log.domain.common.ReportTargetType
import com.theo.log.domain.jpa.entity.Report
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

@Repository
interface ReportRepository : JpaRepository<Report, Long> {

    fun existsByReporterIdAndTargetTypeAndTargetId(
        reporterId: Long,
        targetType: ReportTargetType,
        targetId: Long,
    ): Boolean

    fun deleteByTargetTypeAndTargetId(targetType: ReportTargetType, targetId: Long)

    fun deleteByTargetTypeAndTargetIdIn(targetType: ReportTargetType, targetIds: List<Long>)

    fun findByStatus(status: ReportStatus, pageable: Pageable): Page<Report>

    /** 같은 대상에 쌓인 신고를 한 번에 처리하기 위해 조회한다. */
    fun findByTargetTypeAndTargetIdAndStatus(
        targetType: ReportTargetType,
        targetId: Long,
        status: ReportStatus,
    ): List<Report>

    /** 지정 상태의 신고가 달린 대상 ID 목록. 그 상태의 신고가 없는 대상은 결과에 없다. */
    @Query(
        """
        SELECT DISTINCT r.targetId FROM Report r
        WHERE r.targetType = :targetType AND r.status = :status AND r.targetId IN :targetIds
        """
    )
    fun findReportedTargetIds(
        @Param("targetType") targetType: ReportTargetType,
        @Param("status") status: ReportStatus,
        @Param("targetIds") targetIds: List<Long>,
    ): List<Long>

    /** [targetId, 신고 수] 목록. */
    @Query(
        """
        SELECT r.targetId, COUNT(r) FROM Report r
        WHERE r.targetType = :targetType AND r.targetId IN :targetIds
        GROUP BY r.targetId
        """
    )
    fun countGroupByTargetIds(
        @Param("targetType") targetType: ReportTargetType,
        @Param("targetIds") targetIds: List<Long>,
    ): List<Array<Any>>
}
