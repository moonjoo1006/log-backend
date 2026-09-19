package com.theo.log.domain.jpa.service

import com.theo.log.domain.common.SchedulePhase
import com.theo.log.domain.jpa.repository.ContentRepository
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Pageable
import java.time.LocalDateTime

class ContentServiceTest {

    private val contentRepository = mock(ContentRepository::class.java)
    private val contentService = ContentService(contentRepository)

    /** Mockito matcher를 Kotlin non-null 파라미터 자리에 쓰기 위한 헬퍼. */
    private fun <T> anyArg(): T = Mockito.any()

    private fun <T> eqArg(value: T): T = Mockito.eq(value)

    // 타입을 적어 두지 않으면 Java 반환값이라 eqArg 결과에 null 검사가 붙어 matcher 가 깨진다.
    private val now: LocalDateTime = LocalDateTime.of(2026, 9, 19, 12, 0, 0)
    private val firstPage: Pageable = PageRequest.of(0, 20)

    @Test
    fun `상태 탭은 쿼리의 CASE 값(sortOrder)으로 바꿔 넘긴다`() {
        contentService.findAdminContents(null, null, SchedulePhase.SUSPENDED, now, 0, 20)

        verify(contentRepository).findAdminContents(
            Mockito.isNull(), Mockito.isNull(), eqArg(2), eqArg(now), eqArg(firstPage), anyArg(),
        )
    }

    @Test
    fun `상태 탭이 없으면 전체를 조회한다`() {
        contentService.findAdminContents(null, null, null, now, 0, 20)

        verify(contentRepository).findAdminContents(
            Mockito.isNull(), Mockito.isNull(), Mockito.isNull(), eqArg(now), eqArg(firstPage), anyArg(),
        )
    }
}
