package com.theo.log.domain.jpa.repository

import com.theo.log.domain.common.CategoryType
import com.theo.log.domain.common.ScheduleStatus
import com.theo.log.domain.jpa.entity.Content
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.time.LocalDateTime

@Repository
interface ContentRepository : JpaRepository<Content, Long> {

    fun existsByIsbn(isbn: String): Boolean

    @Query(
        """
        SELECT c FROM Content c
        WHERE (:category IS NULL OR c.categoryType = :category)
          AND (:keyword IS NULL OR c.title LIKE CONCAT('%', :keyword, '%'))
        """
    )
    fun findContents(
        @Param("category") category: CategoryType?,
        @Param("keyword") keyword: String?,
        pageable: Pageable,
    ): Page<Content>

    /**
     * 어드민 목록. 콘텐츠와 스케줄을 함께 조회하고 진행중 → 예정 → 중단 → 종료 → 미예약 순으로 정렬한다.
     * 각 행은 [Content, Schedule?] 이며, 스케줄이 없으면 두 번째 원소가 null 이다.
     *
     * 어드민은 중단(OFF)된 스케줄도 봐야 하므로 status 로 거르지 않는다. 거르면 중단 건이
     * '미예약'과 구분되지 않는다.
     *
     * 콘텐츠당 스케줄이 1개라는 전제(등록 시 1건 생성 + ISBN unique + 기간 겹침 차단)에 기대어
     * 단순 LEFT JOIN 을 쓴다. 같은 콘텐츠를 여러 기간에 재노출하게 되면 "현재 스케줄 1건"만
     * 고르도록 바꿔야 한다.
     *
     * 상태 판정 순서는 ContentApplication.phaseOf 와 같아야 한다. 어긋나면 뱃지와 정렬이 따로 논다.
     */
    @Query(
        value = """
        SELECT c, s FROM Content c
        LEFT JOIN Schedule s ON s.content = c
        WHERE (:category IS NULL OR c.categoryType = :category)
          AND (:keyword IS NULL OR c.title LIKE CONCAT('%', :keyword, '%'))
        ORDER BY
          CASE
            WHEN s.id IS NULL THEN 4
            WHEN s.status = :suspendedStatus THEN 2
            WHEN s.startedAt <= :now AND s.endedAt >= :now THEN 0
            WHEN s.startedAt > :now THEN 1
            ELSE 3
          END ASC,
          s.startedAt DESC,
          c.id DESC
        """,
        countQuery = """
        SELECT COUNT(c) FROM Content c
        WHERE (:category IS NULL OR c.categoryType = :category)
          AND (:keyword IS NULL OR c.title LIKE CONCAT('%', :keyword, '%'))
        """,
    )
    fun findAdminContents(
        @Param("category") category: CategoryType?,
        @Param("keyword") keyword: String?,
        @Param("now") now: LocalDateTime,
        pageable: Pageable,
        @Param("suspendedStatus") suspendedStatus: ScheduleStatus = ScheduleStatus.OFF,
    ): Page<Array<Any?>>
}
