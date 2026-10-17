package com.theo.log.application

import com.theo.log.controller.request.TermsCreateRequest
import com.theo.log.controller.request.TermsStatusUpdateRequest
import com.theo.log.domain.common.TermsStatus
import com.theo.log.domain.exception.BusinessException
import com.theo.log.domain.exception.ErrorCode
import com.theo.log.domain.jpa.entity.Terms
import com.theo.log.domain.jpa.service.TermsService
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.BDDMockito.given
import org.mockito.Mockito
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import java.time.LocalDateTime
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class TermsApplicationTest {

    private val termsService = mock(TermsService::class.java)
    private val termsApplication = TermsApplication(termsService = termsService)

    private fun termsOf(
        status: TermsStatus = TermsStatus.ACTIVE,
        startedAt: LocalDateTime = LocalDateTime.now().minusDays(1),
        endedAt: LocalDateTime = LocalDateTime.now().plusDays(1),
    ) = Terms(
        content = "서비스 이용약관에 동의합니다.",
        required = true,
        startedAt = startedAt,
        endedAt = endedAt,
        status = status,
    )

    private fun requestOf(
        url: String? = "https://example.com/terms/service",
        startedAt: LocalDateTime = LocalDateTime.of(2026, 11, 1, 0, 0, 0),
        endedAt: LocalDateTime = LocalDateTime.of(2099, 12, 31, 23, 59, 59),
    ) = TermsCreateRequest(
        content = "서비스 이용약관(개정)에 동의합니다.",
        url = url,
        required = true,
        startedAt = startedAt,
        endedAt = endedAt,
        sequence = 2,
    )

    /** Mockito matcher를 Kotlin non-null 파라미터 자리에 쓰기 위한 헬퍼. */
    private fun <T> anyArg(): T = Mockito.any()

    /** create 에 넘어간 Terms 를 그대로 돌려주고, 무엇이 넘어갔는지 담아 둔다. */
    private fun captureCreated(): MutableList<Terms> {
        val created = mutableListOf<Terms>()
        given(termsService.create(anyArg())).willAnswer { (it.arguments[0] as Terms).also(created::add) }
        return created
    }

    @Test
    fun `등록하면 요청 값 그대로 사용 상태로 저장된다`() {
        val created = captureCreated()

        val response = termsApplication.createTerms(requestOf())

        assertEquals("서비스 이용약관(개정)에 동의합니다.", created.single().content)
        assertEquals(2, created.single().sequence)
        assertEquals("https://example.com/terms/service", response.url)
        assertEquals(TermsStatus.ACTIVE, response.status)
    }

    @Test
    fun `빈 url 은 null 로 저장한다`() {
        val created = captureCreated()

        termsApplication.createTerms(requestOf(url = "  "))

        assertNull(created.single().url)
    }

    @Test
    fun `종료일이 시작일보다 앞서거나 같으면 등록을 거절한다`() {
        val same = LocalDateTime.of(2026, 11, 1, 0, 0, 0)

        val e = assertThrows<BusinessException> {
            termsApplication.createTerms(requestOf(startedAt = same, endedAt = same))
        }

        assertEquals(ErrorCode.INVALID_TERMS_PERIOD, e.errorCode)
        verify(termsService, never()).create(anyArg())
    }

    @Test
    fun `상태를 사용안함으로 바꾸면 기간 안이어도 노출되지 않는다`() {
        val terms = termsOf()
        given(termsService.getById(1L)).willReturn(terms)

        val response = termsApplication.updateTermsStatus(1L, TermsStatusUpdateRequest(TermsStatus.INACTIVE))

        assertEquals(TermsStatus.INACTIVE, terms.status)
        assertFalse(response.exposed)
    }

    @Test
    fun `목록의 노출 여부는 상태와 기간을 함께 본다`() {
        val now = LocalDateTime.now()
        given(termsService.findAll()).willReturn(
            listOf(
                termsOf(),
                termsOf(status = TermsStatus.INACTIVE),
                termsOf(startedAt = now.minusDays(10), endedAt = now.minusDays(1)),
                termsOf(startedAt = now.plusDays(1), endedAt = now.plusDays(10)),
            )
        )

        val exposed = termsApplication.getAdminTerms().map { it.exposed }

        assertEquals(listOf(true, false, false, false), exposed)
    }
}
