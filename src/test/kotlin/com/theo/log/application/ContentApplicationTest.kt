package com.theo.log.application

import com.theo.log.controller.request.ContentCreateRequest
import com.theo.log.controller.request.ContentQuestionsUpdateRequest
import com.theo.log.controller.request.ContentTagsUpdateRequest
import com.theo.log.controller.request.PurchaseUrlUpdateRequest
import com.theo.log.controller.request.ScheduleStatusUpdateRequest
import com.theo.log.controller.request.ScheduleUpdateRequest
import com.theo.log.domain.common.CategoryType
import com.theo.log.domain.common.SchedulePhase
import com.theo.log.domain.common.ScheduleStatus
import com.theo.log.domain.exception.BusinessException
import com.theo.log.domain.exception.ErrorCode
import com.theo.log.domain.jpa.entity.Content
import com.theo.log.domain.jpa.entity.Schedule
import com.theo.log.domain.jpa.entity.Tag
import com.theo.log.domain.jpa.service.ContentLikeService
import com.theo.log.domain.jpa.service.ContentQuestionService
import com.theo.log.domain.jpa.service.ContentService
import com.theo.log.domain.jpa.service.ContentTagService
import com.theo.log.domain.jpa.service.ReviewService
import com.theo.log.domain.jpa.service.ScheduleService
import com.theo.log.domain.jpa.service.TagService
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.BDDMockito.given
import org.mockito.Mockito
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.springframework.data.domain.PageImpl
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ContentApplicationTest {

    private val contentService = mock(ContentService::class.java)
    private val scheduleService = mock(ScheduleService::class.java)
    private val contentQuestionService = mock(ContentQuestionService::class.java)
    private val contentTagService = mock(ContentTagService::class.java)
    private val tagService = mock(TagService::class.java)
    private val contentApplication = ContentApplication(
        contentService = contentService,
        reviewService = mock(ReviewService::class.java),
        contentLikeService = mock(ContentLikeService::class.java),
        scheduleService = scheduleService,
        contentQuestionService = contentQuestionService,
        contentTagService = contentTagService,
        tagService = tagService,
    )

    /** Mockito matcher/captor를 Kotlin non-null 파라미터 자리에 쓰기 위한 헬퍼. */
    private fun <T> anyArg(): T = Mockito.any()

    private fun <T> capture(captor: ArgumentCaptor<T>): T = captor.capture()

    private val startedAt = LocalDateTime.of(2026, 8, 31, 0, 0, 0)
    private val endedAt = LocalDateTime.of(2026, 9, 6, 23, 59, 59)

    private fun request(
        isbn: String? = "9788934972464",
        purchaseUrl: String? = null,
    ) = ContentCreateRequest(
        categoryType = CategoryType.BOOK,
        title = "사피엔스",
        isbn = isbn,
        purchaseUrl = purchaseUrl,
    )

    private fun givenContentSaved() {
        given(contentService.create(anyArg())).willAnswer { it.arguments[0] as Content }
    }

    @Test
    fun `콘텐츠를 등록해도 스케줄은 만들지 않는다`() {
        givenContentSaved()

        contentApplication.createContent(request())

        val captor: ArgumentCaptor<Content> = ArgumentCaptor.forClass(Content::class.java)
        verify(contentService).create(capture(captor))
        assertEquals("사피엔스", captor.value.title)
        verify(scheduleService, never()).create(anyArg())
        verify(scheduleService, never()).existsOverlapped(anyArg(), anyArg(), anyArg())
    }

    @Test
    fun `이미 등록된 ISBN이면 등록에 실패한다`() {
        given(contentService.existsByIsbn("9788934972464")).willReturn(true)

        val e = assertFailsWith<BusinessException> { contentApplication.createContent(request()) }

        assertEquals(ErrorCode.DUPLICATE_CONTENT, e.errorCode)
        verify(contentService, never()).create(anyArg())
    }

    private fun givenAdminContents(vararg schedules: Schedule?) {
        val rows = schedules.map { arrayOf<Any?>(it?.content ?: content(), it) }
        given(
            contentService.findAdminContents(
                anyArg(), anyArg(), anyArg(), anyArg(), Mockito.anyInt(), Mockito.anyInt(),
            ),
        ).willReturn(PageImpl(rows))
    }

    @Test
    fun `상태 탭 조건을 목록 조회에 넘긴다`() {
        givenAdminContents(null)

        contentApplication.getAdminContents(null, null, SchedulePhase.UPCOMING, 0, 20)

        verify(contentService).findAdminContents(
            Mockito.isNull(), Mockito.isNull(), Mockito.eq(SchedulePhase.UPCOMING), anyArg(), Mockito.eq(0), Mockito.eq(20),
        )
    }

    private fun content() = Content(categoryType = CategoryType.BOOK, title = "사피엔스")

    private fun schedule(startedAt: LocalDateTime, endedAt: LocalDateTime) =
        Schedule(content = content(), startedAt = startedAt, endedAt = endedAt)

    @Test
    fun `어드민 목록은 노출 기간과 진행 상태를 함께 내려준다`() {
        val now = LocalDateTime.now()
        givenAdminContents(
            schedule(now.minusDays(1), now.plusDays(1)),
            schedule(now.plusDays(10), now.plusDays(17)),
            schedule(now.minusDays(30), now.minusDays(1)),
            null,
        )

        val items = contentApplication.getAdminContents(null, null, null, 0, 20).content

        assertEquals(
            listOf(SchedulePhase.ONGOING, SchedulePhase.UPCOMING, SchedulePhase.ENDED, SchedulePhase.NONE),
            items.map { it.schedulePhase },
        )
        assertNull(items[3].startedAt)
        assertNull(items[3].endedAt)
    }

    @Test
    fun `오늘 시작하는 스케줄은 진행중으로 본다`() {
        // 시작일 00시 00분 00초 ~ 종료일 23시 59분 59초 컨벤션. 시작 당일에 예정으로 새면 안 된다.
        val today = LocalDate.now()
        givenAdminContents(
            schedule(today.atStartOfDay(), today.plusDays(6).atTime(23, 59, 59)),
        )

        val item = contentApplication.getAdminContents(null, null, null, 0, 20).content.first()

        assertEquals(SchedulePhase.ONGOING, item.schedulePhase)
    }

    @Test
    fun `중단된 스케줄은 기간과 무관하게 SUSPENDED로 본다`() {
        val now = LocalDateTime.now()
        val suspended = schedule(now.minusDays(1), now.plusDays(1))
            .also { it.changeStatus(ScheduleStatus.OFF) }
        givenAdminContents(suspended)

        val item = contentApplication.getAdminContents(null, null, null, 0, 20).content.first()

        assertEquals(SchedulePhase.SUSPENDED, item.schedulePhase)
    }

    @Test
    fun `노출 기간을 수정할 때 자기 자신은 겹침 대상에서 뺀다`() {
        val existing = schedule(startedAt, endedAt)
        given(contentService.getById(1L)).willReturn(existing.content)
        given(scheduleService.findByContentId(1L)).willReturn(existing)
        val newStartedAt = startedAt.plusDays(1)
        val newEndedAt = endedAt.plusDays(1)

        contentApplication.updateSchedule(
            1L,
            ScheduleUpdateRequest(newStartedAt, newEndedAt, "9월 필독서"),
        )

        verify(scheduleService).existsOverlapped(newStartedAt, newEndedAt, existing.id)
        assertEquals(newStartedAt, existing.startedAt)
        assertEquals(newEndedAt, existing.endedAt)
        assertEquals("9월 필독서", existing.memo)
    }

    @Test
    fun `스케줄이 없는 콘텐츠는 기간을 설정하면 새로 만든다`() {
        val content = content()
        given(contentService.getById(1L)).willReturn(content)
        given(scheduleService.findByContentId(1L)).willReturn(null)
        given(scheduleService.create(anyArg())).willAnswer { it.arguments[0] as Schedule }

        contentApplication.updateSchedule(1L, ScheduleUpdateRequest(startedAt, endedAt, null))

        val captor: ArgumentCaptor<Schedule> = ArgumentCaptor.forClass(Schedule::class.java)
        verify(scheduleService).create(capture(captor))
        assertEquals(startedAt, captor.value.startedAt)
        assertEquals(ScheduleStatus.ON, captor.value.status)
    }

    @Test
    fun `노출 기간 수정도 다른 스케줄과 겹치면 실패한다`() {
        val existing = schedule(startedAt, endedAt)
        given(contentService.getById(1L)).willReturn(existing.content)
        given(scheduleService.findByContentId(1L)).willReturn(existing)
        given(scheduleService.existsOverlapped(anyArg(), anyArg(), anyArg())).willReturn(true)

        val e = assertFailsWith<BusinessException> {
            contentApplication.updateSchedule(1L, ScheduleUpdateRequest(startedAt, endedAt, null))
        }

        assertEquals(ErrorCode.SCHEDULE_OVERLAPPED, e.errorCode)
    }

    @Test
    fun `노출을 중단할 때는 겹침을 보지 않는다`() {
        val existing = schedule(startedAt, endedAt)
        given(scheduleService.findByContentId(1L)).willReturn(existing)

        val response = contentApplication.updateScheduleStatus(
            1L,
            ScheduleStatusUpdateRequest(ScheduleStatus.OFF),
        )

        assertEquals(ScheduleStatus.OFF, existing.status)
        assertEquals(SchedulePhase.SUSPENDED, response.schedulePhase)
        verify(scheduleService, never()).existsOverlapped(anyArg(), anyArg(), anyArg())
    }

    @Test
    fun `재개하려는 기간을 다른 콘텐츠가 차지했으면 실패한다`() {
        val existing = schedule(startedAt, endedAt).also { it.changeStatus(ScheduleStatus.OFF) }
        given(scheduleService.findByContentId(1L)).willReturn(existing)
        given(scheduleService.existsOverlapped(startedAt, endedAt, existing.id)).willReturn(true)

        val e = assertFailsWith<BusinessException> {
            contentApplication.updateScheduleStatus(1L, ScheduleStatusUpdateRequest(ScheduleStatus.ON))
        }

        assertEquals(ErrorCode.SCHEDULE_OVERLAPPED, e.errorCode)
        assertEquals(ScheduleStatus.OFF, existing.status)
    }

    @Test
    fun `스케줄이 없는 콘텐츠는 중단할 수 없다`() {
        given(scheduleService.findByContentId(1L)).willReturn(null)

        val e = assertFailsWith<BusinessException> {
            contentApplication.updateScheduleStatus(1L, ScheduleStatusUpdateRequest(ScheduleStatus.OFF))
        }

        assertEquals(ErrorCode.SCHEDULE_NOT_FOUND, e.errorCode)
    }

    @Test
    fun `ISBN이 빈 문자열이면 중복 검사 없이 null로 저장한다`() {
        givenContentSaved()

        contentApplication.createContent(request(isbn = ""))

        val captor: ArgumentCaptor<Content> = ArgumentCaptor.forClass(Content::class.java)
        verify(contentService).create(capture(captor))
        assertNull(captor.value.isbn)
    }

    @Test
    fun `등록할 때 구매 링크를 함께 저장한다`() {
        givenContentSaved()

        contentApplication.createContent(request(purchaseUrl = "https://link.coupang.com/a/abc123"))

        val captor: ArgumentCaptor<Content> = ArgumentCaptor.forClass(Content::class.java)
        verify(contentService).create(capture(captor))
        assertEquals("https://link.coupang.com/a/abc123", captor.value.purchaseUrl)
    }

    @Test
    fun `등록된 콘텐츠의 구매 링크를 바꾼다`() {
        val content = content()
        given(contentService.getById(1L)).willReturn(content)

        contentApplication.updatePurchaseUrl(1L, PurchaseUrlUpdateRequest("https://link.coupang.com/a/abc123"))

        assertEquals("https://link.coupang.com/a/abc123", content.purchaseUrl)
    }

    @Test
    fun `구매 링크를 null로 보내면 지운다`() {
        val content = Content(categoryType = CategoryType.BOOK, title = "사피엔스", purchaseUrl = "https://link.coupang.com/a/abc123")
        given(contentService.getById(1L)).willReturn(content)

        contentApplication.updatePurchaseUrl(1L, PurchaseUrlUpdateRequest(null))

        assertNull(content.purchaseUrl)
    }

    @Test
    fun `추천 질문은 앞뒤 공백을 지우고 보낸 순서대로 저장한다`() {
        given(contentService.getById(1L)).willReturn(content())
        given(contentQuestionService.replaceForContent(1L, listOf("인상 깊은 장면은?", "누구에게 추천하나요?")))
            .willReturn(emptyList())

        contentApplication.replaceQuestions(1L, ContentQuestionsUpdateRequest(listOf("  인상 깊은 장면은? ", "누구에게 추천하나요?")))

        verify(contentQuestionService).replaceForContent(1L, listOf("인상 깊은 장면은?", "누구에게 추천하나요?"))
    }

    @Test
    fun `빈 추천 질문이 있으면 저장하지 않고 INVALID_CONTENT_QUESTION`() {
        given(contentService.getById(1L)).willReturn(content())

        val e = assertFailsWith<BusinessException> {
            contentApplication.replaceQuestions(1L, ContentQuestionsUpdateRequest(listOf("질문", "   ")))
        }

        assertEquals(ErrorCode.INVALID_CONTENT_QUESTION, e.errorCode)
        Mockito.verifyNoInteractions(contentQuestionService)
    }

    @Test
    fun `128자를 넘는 추천 질문은 INVALID_CONTENT_QUESTION`() {
        given(contentService.getById(1L)).willReturn(content())

        val e = assertFailsWith<BusinessException> {
            contentApplication.replaceQuestions(1L, ContentQuestionsUpdateRequest(listOf("가".repeat(129))))
        }

        assertEquals(ErrorCode.INVALID_CONTENT_QUESTION, e.errorCode)
    }

    @Test
    fun `없는 콘텐츠의 추천 질문은 저장하지 않는다`() {
        given(contentService.getById(1L)).willThrow(NoSuchElementException("존재하지 않는 콘텐츠입니다."))

        assertFailsWith<NoSuchElementException> {
            contentApplication.replaceQuestions(1L, ContentQuestionsUpdateRequest(listOf("질문")))
        }

        Mockito.verifyNoInteractions(contentQuestionService)
    }

    @Test
    fun `책 태그 저장 시 중복 ID 는 한 번만 붙인다`() {
        given(contentService.getById(1L)).willReturn(Content(categoryType = CategoryType.BOOK, title = "사피엔스"))
        given(tagService.findAllByIds(listOf(3L, 7L))).willReturn(listOf(Tag(name = "소설"), Tag(name = "에세이")))

        contentApplication.replaceTags(1L, ContentTagsUpdateRequest(tagIds = listOf(3L, 7L, 3L)))

        verify(contentTagService).replaceForContent(1L, listOf(3L, 7L))
    }

    @Test
    fun `책 태그 저장 시 없는 태그 ID 가 있으면 404 예외가 나고 저장하지 않는다`() {
        given(contentService.getById(1L)).willReturn(Content(categoryType = CategoryType.BOOK, title = "사피엔스"))
        given(tagService.findAllByIds(listOf(3L, 99L))).willReturn(listOf(Tag(name = "소설")))

        assertFailsWith<NoSuchElementException> {
            contentApplication.replaceTags(1L, ContentTagsUpdateRequest(tagIds = listOf(3L, 99L)))
        }

        verify(contentTagService, never()).replaceForContent(Mockito.anyLong(), anyArg())
    }

    @Test
    fun `책 상세는 붙은 태그를 함께 내려준다`() {
        val content = Content(categoryType = CategoryType.BOOK, title = "사피엔스")
        given(contentService.getById(1L)).willReturn(content)
        given(contentTagService.findTagsByContentId(1L)).willReturn(listOf(Tag(name = "역사"), Tag(name = "인문")))

        val response = contentApplication.getDetail(1L)

        assertEquals(listOf("역사", "인문"), response.tags.map { it.name })
    }

    @Test
    fun `콘텐츠 목록은 태그를 한 번에 모아 오고 태그 없는 책은 빈 목록이다`() {
        val content = Content(categoryType = CategoryType.BOOK, title = "사피엔스")
        given(contentService.findContents(null, null, 0, 20)).willReturn(PageImpl(listOf(content)))
        given(contentTagService.findTagsByContentIds(listOf(content.id))).willReturn(emptyMap())

        val page = contentApplication.getContents(null, null, 0, 20)

        assertEquals(emptyList(), page.content[0].tags)
        verify(contentTagService).findTagsByContentIds(listOf(content.id))
    }
}
