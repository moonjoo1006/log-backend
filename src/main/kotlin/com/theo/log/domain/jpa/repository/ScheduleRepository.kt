package com.theo.log.domain.jpa.repository

import com.theo.log.domain.common.ScheduleStatus
import com.theo.log.domain.jpa.entity.Schedule
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.time.LocalDateTime

@Repository
interface ScheduleRepository : JpaRepository<Schedule, Long> {

    @Query("SELECT s FROM Schedule s JOIN FETCH s.content WHERE s.status = :status AND s.startedAt <= :now AND s.endedAt >= :now")
    fun findCurrentSchedules(
        @Param("now") now: LocalDateTime,
        @Param("status") status: ScheduleStatus = ScheduleStatus.ON,
    ): List<Schedule>

    @Query("SELECT s FROM Schedule s JOIN FETCH s.content WHERE s.content.id = :contentId AND s.status = :status AND s.startedAt <= :now AND s.endedAt >= :now")
    fun findCurrentScheduleByContentId(
        @Param("contentId") contentId: Long,
        @Param("now") now: LocalDateTime,
        @Param("status") status: ScheduleStatus = ScheduleStatus.ON,
    ): Schedule?

    /**
     * 콘텐츠의 스케줄. 콘텐츠당 1건이라는 전제(기간 설정에서 없을 때만 만들고 있으면 기간만 바꿈 + ISBN unique)에 기댄다.
     * 중단(OFF) 건도 포함.
     */
    fun findByContentId(contentId: Long): Schedule?

    /** 베스트 리뷰가 선정된 콘텐츠의 스케줄을 노출 종료일 최신순으로. 베스트 공지 팝업은 첫 건만 쓴다. */
    @Query(
        """
        SELECT s FROM Schedule s JOIN FETCH s.content
        WHERE EXISTS (
            SELECT 1 FROM Review r
            WHERE r.content.id = s.content.id
              AND r.best = true
              AND r.status = com.theo.log.domain.common.ReviewStatus.PUBLISHED
        )
        ORDER BY s.endedAt DESC
        """
    )
    fun findWithBestReview(pageable: Pageable): List<Schedule>

    /** 어드민 달력용. 주어진 기간과 하루라도 겹치는 스케줄을 시작일 순으로. 달력은 중단(OFF) 건도 보여주므로 status 로 거르지 않는다. */
    @Query(
        """
        SELECT s FROM Schedule s JOIN FETCH s.content
        WHERE s.startedAt <= :endedAt AND s.endedAt >= :startedAt
        ORDER BY s.startedAt
        """
    )
    fun findOverlapping(
        @Param("startedAt") startedAt: LocalDateTime,
        @Param("endedAt") endedAt: LocalDateTime,
    ): List<Schedule>

    /**
     * 주어진 기간과 하루라도 겹치는 노출중(ON) 스케줄이 있는지. 한 기간에는 한 권만 노출한다.
     * 기존 스케줄을 수정·재개할 때는 자기 자신이 걸리므로 excludeScheduleId 로 제외한다.
     */
    @Query(
        """
        SELECT COUNT(s) > 0 FROM Schedule s
        WHERE s.status = :status
          AND s.startedAt <= :endedAt AND s.endedAt >= :startedAt
          AND (:excludeScheduleId IS NULL OR s.id <> :excludeScheduleId)
        """
    )
    fun existsOverlapped(
        @Param("startedAt") startedAt: LocalDateTime,
        @Param("endedAt") endedAt: LocalDateTime,
        @Param("excludeScheduleId") excludeScheduleId: Long?,
        @Param("status") status: ScheduleStatus = ScheduleStatus.ON,
    ): Boolean

    @Query(
        value = "SELECT s FROM Schedule s JOIN FETCH s.content WHERE s.status = :status",
        countQuery = "SELECT COUNT(s) FROM Schedule s WHERE s.status = :status",
    )
    fun findAllWithContent(
        pageable: Pageable,
        @Param("status") status: ScheduleStatus = ScheduleStatus.ON,
    ): Page<Schedule>
}
