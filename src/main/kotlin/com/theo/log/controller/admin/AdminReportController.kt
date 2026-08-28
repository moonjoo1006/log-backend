package com.theo.log.controller.admin

import com.theo.log.application.AdminReportApplication
import com.theo.log.controller.request.ReportProcessRequest
import com.theo.log.controller.response.AdminReportListItemResponse
import com.theo.log.domain.common.ReportStatus
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.data.domain.Page
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@Tag(name = "Admin - Report", description = "어드민 신고 처리 API")
@RestController
@RequestMapping("/admin/reports")
class AdminReportController(
    val adminReportApplication: AdminReportApplication,
) {

    @Operation(
        summary = "신고 목록 조회 (어드민)",
        description = "최신순. status로 필터 가능. 신고 대상의 원문·작성자·현재 상태와 같은 대상에 쌓인 신고 수를 함께 반환한다. " +
            "대상이 이미 삭제됐으면 원문 관련 필드는 null이다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
    )
    @GetMapping
    fun getReports(
        @Parameter(description = "상태 필터 (PENDING, ACCEPTED, REJECTED)")
        @RequestParam(required = false) status: ReportStatus?,
        @Parameter(description = "페이지 번호 (0부터 시작)") @RequestParam(defaultValue = "0") page: Int,
        @Parameter(description = "페이지 크기") @RequestParam(defaultValue = "20") size: Int,
    ): Page<AdminReportListItemResponse> {
        return adminReportApplication.getReports(status, page, size)
    }

    @Operation(
        summary = "신고 승인 (어드민)",
        description = "대상을 BLOCKED로 바꿔 앱에서 가린다. 같은 대상에 쌓인 미처리 신고도 함께 승인 처리된다. " +
            "하드 딜리트가 아니므로 리뷰는 복구할 수 있다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "204", description = "처리 성공"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 신고 또는 이미 삭제된 대상"),
    )
    @PostMapping("/{reportId}/accept")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun accept(
        @Parameter(description = "신고 ID") @PathVariable reportId: Long,
        @RequestBody(required = false) request: ReportProcessRequest?,
    ) {
        adminReportApplication.accept(reportId, request?.memo)
    }

    @Operation(summary = "신고 반려 (어드민)", description = "대상은 그대로 두고 이 신고만 처리 완료로 남긴다.")
    @ApiResponses(
        ApiResponse(responseCode = "204", description = "처리 성공"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 신고"),
    )
    @PostMapping("/{reportId}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun reject(
        @Parameter(description = "신고 ID") @PathVariable reportId: Long,
        @RequestBody(required = false) request: ReportProcessRequest?,
    ) {
        adminReportApplication.reject(reportId, request?.memo)
    }

    @Operation(
        summary = "승인 번복 (어드민)",
        description = "가려진 리뷰를 다시 노출하고 그 대상의 승인 건들을 반려로 바꾼다. 리뷰만 지원한다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "204", description = "처리 성공"),
        ApiResponse(responseCode = "400", description = "댓글은 복구할 수 없음"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 신고 또는 이미 삭제된 대상"),
    )
    @PostMapping("/{reportId}/restore")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun restore(
        @Parameter(description = "신고 ID") @PathVariable reportId: Long,
        @RequestBody(required = false) request: ReportProcessRequest?,
    ) {
        adminReportApplication.restore(reportId, request?.memo)
    }
}
