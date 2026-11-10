package com.theo.log.controller.admin

import com.theo.log.application.TermsApplication
import com.theo.log.controller.request.TermsCreateRequest
import com.theo.log.controller.request.TermsStatusUpdateRequest
import com.theo.log.controller.request.TermsUpdateRequest
import com.theo.log.controller.response.AdminTermsListItemResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@Tag(name = "Admin - Terms", description = "어드민 약관 API")
@RestController
@RequestMapping("/admin/terms")
class AdminTermsController(
    val termsApplication: TermsApplication,
) {

    @Operation(
        summary = "약관 목록 조회 (어드민)",
        description = "사용안함·기간 만료 약관까지 최근 등록순으로 전부 반환한다. " +
            "exposed 는 지금 가입 화면(GET /terms)에 노출되는지 여부다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
    )
    @GetMapping
    fun getTerms(): List<AdminTermsListItemResponse> {
        return termsApplication.getAdminTerms()
    }

    @Operation(
        summary = "약관 등록 (어드민)",
        description = "내용이 바뀐 개정은 기존 약관을 고치지 말고 새로 등록한 뒤 옛 약관을 사용안함으로 돌린다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "201", description = "등록 성공"),
        ApiResponse(responseCode = "400", description = "종료일이 시작일보다 앞서거나 같음, 또는 입력값 오류"),
    )
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun createTerms(
        @Valid @RequestBody request: TermsCreateRequest,
    ): AdminTermsListItemResponse {
        return termsApplication.createTerms(request)
    }

    @Operation(
        summary = "약관 수정 (어드민)",
        description = "제목·URL·기간·순서를 바꾼다. 이미 동의한 사람의 기록도 바뀐 제목·URL 을 가리키므로 오타 수정에만 쓴다. " +
            "필수 여부와 사용 상태는 바꾸지 않는다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "수정 성공"),
        ApiResponse(responseCode = "400", description = "종료일이 시작일보다 앞서거나 같음, 또는 입력값 오류"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 약관"),
    )
    @PutMapping("/{termsId}")
    fun updateTerms(
        @Parameter(description = "약관 ID") @PathVariable termsId: Long,
        @Valid @RequestBody request: TermsUpdateRequest,
    ): AdminTermsListItemResponse {
        return termsApplication.updateTerms(termsId, request)
    }

    @Operation(summary = "약관 사용 / 사용안함 (어드민)", description = "status=INACTIVE 면 기간 안이어도 가입 화면에서 빠진다.")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "변경 성공"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 약관"),
    )
    @PatchMapping("/{termsId}/status")
    fun updateTermsStatus(
        @Parameter(description = "약관 ID") @PathVariable termsId: Long,
        @Valid @RequestBody request: TermsStatusUpdateRequest,
    ): AdminTermsListItemResponse {
        return termsApplication.updateTermsStatus(termsId, request)
    }
}
