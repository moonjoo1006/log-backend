package com.theo.log.domain.jpa.service

import com.theo.log.domain.common.ReportStatus
import com.theo.log.domain.common.ReportTargetType
import com.theo.log.domain.jpa.entity.Report
import com.theo.log.domain.jpa.repository.ReportRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ReportService(val reportRepository: ReportRepository) {

    @Transactional
    fun create(report: Report): Report {
        return reportRepository.save(report)
    }

    @Transactional(readOnly = true)
    fun existsReport(reporterId: Long, targetType: ReportTargetType, targetId: Long): Boolean {
        return reportRepository.existsByReporterIdAndTargetTypeAndTargetId(reporterId, targetType, targetId)
    }

    /** 신고 대상이 삭제될 때 호출한다. 소프트 참조라 DB가 정리해주지 않는다. */
    @Transactional
    fun deleteByTarget(targetType: ReportTargetType, targetId: Long) {
        reportRepository.deleteByTargetTypeAndTargetId(targetType, targetId)
    }

    @Transactional
    fun deleteByTargets(targetType: ReportTargetType, targetIds: List<Long>) {
        if (targetIds.isEmpty()) return
        reportRepository.deleteByTargetTypeAndTargetIdIn(targetType, targetIds)
    }

    @Transactional(readOnly = true)
    fun getById(reportId: Long): Report {
        return reportRepository.findById(reportId)
            .orElseThrow { NoSuchElementException("존재하지 않는 신고입니다.") }
    }

    /** status가 null이면 전체. 최신순. */
    @Transactional(readOnly = true)
    fun findAll(status: ReportStatus?, page: Int, size: Int): Page<Report> {
        val pageable = PageRequest.of(page, size, Sort.by("id").descending())
        return if (status == null) {
            reportRepository.findAll(pageable)
        } else {
            reportRepository.findByStatus(status, pageable)
        }
    }

    @Transactional(readOnly = true)
    fun findByTargetAndStatus(
        targetType: ReportTargetType,
        targetId: Long,
        status: ReportStatus,
    ): List<Report> {
        return reportRepository.findByTargetTypeAndTargetIdAndStatus(targetType, targetId, status)
    }

    /** 대상 목록 중 지정 상태의 신고가 달린 대상 ID 집합. */
    @Transactional(readOnly = true)
    fun findReportedTargetIds(
        targetType: ReportTargetType,
        status: ReportStatus,
        targetIds: List<Long>,
    ): Set<Long> {
        if (targetIds.isEmpty()) return emptySet()
        return reportRepository.findReportedTargetIds(targetType, status, targetIds).toSet()
    }

    /** 대상별 신고 수. 신고가 없는 대상은 키가 없으므로 조회 측에서 0으로 처리한다. */
    @Transactional(readOnly = true)
    fun countByTargets(targetType: ReportTargetType, targetIds: List<Long>): Map<Long, Long> {
        if (targetIds.isEmpty()) return emptyMap()
        return reportRepository.countGroupByTargetIds(targetType, targetIds)
            .associate { it[0] as Long to it[1] as Long }
    }
}
