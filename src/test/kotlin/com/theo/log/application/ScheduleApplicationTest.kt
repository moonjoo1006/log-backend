package com.theo.log.application

import com.theo.log.domain.common.CategoryType
import com.theo.log.domain.common.ScheduleStatus
import com.theo.log.domain.jpa.entity.Content
import com.theo.log.domain.jpa.entity.Schedule
import com.theo.log.domain.jpa.entity.Tag
import com.theo.log.domain.jpa.service.ContentLikeService
import com.theo.log.domain.jpa.service.ContentTagService
import com.theo.log.domain.jpa.service.ReviewService
import com.theo.log.domain.jpa.service.ScheduleService
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.test.assertEquals

class ScheduleApplicationTest {

    private val scheduleService = mock(ScheduleService::class.java)
    private val contentTagService = mock(ContentTagService::class.java)
    private val scheduleApplication = ScheduleApplication(
        scheduleService = scheduleService,
        reviewService = mock(ReviewService::class.java),
        contentLikeService = mock(ContentLikeService::class.java),
        contentTagService = contentTagService,
    )

    /** Mockito matcher를 Kotlin non-null 파라미터 자리에 쓰기 위한 헬퍼. */
    private fun <T> anyArg(): T = Mockito.any()

    @Test
    fun `달력 조회는 날짜를 하루의 시작과 끝으로 넓혀 찾는다`() {
        // 스케줄은 시작일 00:00:00 ~ 종료일 23:59:59 로 저장된다. 10/31 에 시작하는 스케줄도 걸려야 한다.
        scheduleApplication.getAdminSchedules(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31))

        verify(scheduleService).findOverlapping(
            LocalDateTime.of(2026, 10, 1, 0, 0, 0),
            LocalDateTime.of(2026, 10, 31, 23, 59, 59),
        )
    }

    @Test
    fun `달력 조회는 책 정보와 스케줄 상태를 함께 내려준다`() {
        val content = Content(categoryType = CategoryType.BOOK, title = "사피엔스")
        val suspended = Schedule(
            content = content,
            startedAt = LocalDateTime.of(2026, 10, 1, 0, 0, 0),
            endedAt = LocalDateTime.of(2026, 10, 7, 23, 59, 59),
            memo = "10월 필독서",
        ).also { it.changeStatus(ScheduleStatus.OFF) }
        given(scheduleService.findOverlapping(anyArg(), anyArg())).willReturn(listOf(suspended))

        val item = scheduleApplication.getAdminSchedules(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 10, 31)).single()

        assertEquals("사피엔스", item.title)
        assertEquals(ScheduleStatus.OFF, item.status)
        assertEquals("10월 필독서", item.memo)
        assertEquals(LocalDateTime.of(2026, 10, 7, 23, 59, 59), item.endedAt)
    }

    @Test
    fun `이번 기간 책 목록은 책마다 붙은 태그를 함께 내려준다`() {
        val content = Content(categoryType = CategoryType.BOOK, title = "사피엔스")
        val schedule = Schedule(
            content = content,
            startedAt = LocalDateTime.of(2026, 11, 1, 0, 0, 0),
            endedAt = LocalDateTime.of(2026, 11, 7, 23, 59, 59),
        )
        given(scheduleService.findCurrentSchedules()).willReturn(listOf(schedule))
        given(contentTagService.findTagsByContentIds(listOf(content.id)))
            .willReturn(mapOf(content.id to listOf(Tag(name = "역사"))))

        val response = scheduleApplication.getCurrentSchedules()

        assertEquals(listOf("역사"), response[0].tags.map { it.name })
    }
}
