package com.theo.log.application

import com.theo.log.controller.request.TermsCreateRequest
import com.theo.log.controller.request.TermsStatusUpdateRequest
import com.theo.log.controller.request.TermsUpdateRequest
import com.theo.log.controller.response.AdminTermsListItemResponse
import com.theo.log.controller.response.TermsResponse
import com.theo.log.domain.common.TermsStatus
import com.theo.log.domain.exception.BusinessException
import com.theo.log.domain.exception.ErrorCode
import com.theo.log.domain.jpa.entity.Terms
import com.theo.log.domain.jpa.service.TermsService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
class TermsApplication(
    val termsService: TermsService,
) {

    fun getActiveTerms(): List<TermsResponse> {
        return termsService.findActiveTerms().map { terms ->
            TermsResponse(
                id = terms.id,
                title = terms.title,
                url = terms.url,
                required = terms.required,
                sequence = terms.sequence,
            )
        }
    }

    /** 사용안함·기간 만료 약관까지 전부. 최근 등록순. */
    fun getAdminTerms(): List<AdminTermsListItemResponse> {
        val now = LocalDateTime.now()
        return termsService.findAll().map { adminResponseOf(it, now) }
    }

    @Transactional
    fun createTerms(request: TermsCreateRequest): AdminTermsListItemResponse {
        validatePeriod(request.startedAt, request.endedAt)
        val terms = termsService.create(
            Terms(
                title = request.title,
                url = request.url?.takeIf { it.isNotBlank() },
                required = request.required,
                startedAt = request.startedAt,
                endedAt = request.endedAt,
                sequence = request.sequence,
            )
        )
        return adminResponseOf(terms, LocalDateTime.now())
    }

    /**
     * 제목·URL·기간·순서 수정. terms_agreement 는 약관 id 만 가리키므로, 제목·URL 을 바꾸면 이미 동의한 사람의 기록도
     * 바뀐 값을 가리킨다. 오타 수정용이고, 내용이 바뀐 개정은 새로 등록하고 옛 약관을 사용안함으로 돌린다.
     */
    @Transactional
    fun updateTerms(termsId: Long, request: TermsUpdateRequest): AdminTermsListItemResponse {
        validatePeriod(request.startedAt, request.endedAt)
        val terms = termsService.getById(termsId)
        terms.update(
            title = request.title,
            url = request.url?.takeIf { it.isNotBlank() },
            startedAt = request.startedAt,
            endedAt = request.endedAt,
            sequence = request.sequence,
        )
        return adminResponseOf(terms, LocalDateTime.now())
    }

    @Transactional
    fun updateTermsStatus(termsId: Long, request: TermsStatusUpdateRequest): AdminTermsListItemResponse {
        val terms = termsService.getById(termsId)
        terms.changeStatus(request.status)
        return adminResponseOf(terms, LocalDateTime.now())
    }

    private fun validatePeriod(startedAt: LocalDateTime, endedAt: LocalDateTime) {
        if (!startedAt.isBefore(endedAt)) {
            throw BusinessException(ErrorCode.INVALID_TERMS_PERIOD)
        }
    }

    private fun adminResponseOf(terms: Terms, now: LocalDateTime) = AdminTermsListItemResponse(
        id = terms.id,
        title = terms.title,
        url = terms.url,
        required = terms.required,
        startedAt = terms.startedAt,
        endedAt = terms.endedAt,
        sequence = terms.sequence,
        status = terms.status,
        // TermsRepository.findActiveTerms 와 같은 조건 (시작·종료 시각 포함)
        exposed = terms.status == TermsStatus.ACTIVE && !terms.startedAt.isAfter(now) && !terms.endedAt.isBefore(now),
        createdAt = terms.createdAt,
    )
}
