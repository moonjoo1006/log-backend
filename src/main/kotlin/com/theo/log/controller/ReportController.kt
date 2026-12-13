package com.theo.log.controller

import com.theo.log.application.ReportApplication
import com.theo.log.controller.request.ReportCreateRequest
import com.theo.log.controller.response.ReportCreateResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@Tag(name = "Report", description = "신고 API")
@RestController
class ReportController(
    val reportApplication: ReportApplication,
) {

    @Operation(summary = "리뷰 신고", description = "리뷰를 신고한다. 같은 대상은 1회만 신고할 수 있다.")
    @ApiResponses(
        ApiResponse(responseCode = "201", description = "신고 접수"),
        ApiResponse(responseCode = "400", description = "본인이 작성한 리뷰"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 리뷰"),
        ApiResponse(responseCode = "409", description = "이미 신고한 리뷰"),
    )
    @PostMapping("/reviews/{reviewId}/reports")
    @ResponseStatus(HttpStatus.CREATED)
    fun reportReview(
        @Parameter(description = "리뷰 ID") @PathVariable reviewId: Long,
        @Parameter(description = "유저 ID") @RequestHeader("X-User-Id") userId: Long,
        @RequestBody request: ReportCreateRequest,
    ): ReportCreateResponse {
        return reportApplication.reportReview(reviewId, userId, request)
    }

    @Operation(summary = "리뷰 댓글 신고", description = "댓글을 신고한다. 같은 대상은 1회만 신고할 수 있다.")
    @ApiResponses(
        ApiResponse(responseCode = "201", description = "신고 접수"),
        ApiResponse(responseCode = "400", description = "본인이 작성한 댓글"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 댓글"),
        ApiResponse(responseCode = "409", description = "이미 신고한 댓글"),
    )
    @PostMapping("/reviews/comments/{commentId}/reports")
    @ResponseStatus(HttpStatus.CREATED)
    fun reportComment(
        @Parameter(description = "댓글 ID") @PathVariable commentId: Long,
        @Parameter(description = "유저 ID") @RequestHeader("X-User-Id") userId: Long,
        @RequestBody request: ReportCreateRequest,
    ): ReportCreateResponse {
        return reportApplication.reportComment(commentId, userId, request)
    }

    @Operation(
        summary = "회원 신고",
        description = "회원을 신고한다. 기록만 남고 제재는 없다(운영자가 어드민에서 판단). 같은 회원은 1회만 신고할 수 있다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "201", description = "신고 접수"),
        ApiResponse(responseCode = "400", description = "본인 신고"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 회원"),
        ApiResponse(responseCode = "409", description = "이미 신고한 회원 또는 탈퇴한 회원"),
    )
    @PostMapping("/users/{userId}/reports")
    @ResponseStatus(HttpStatus.CREATED)
    fun reportUser(
        @Parameter(description = "신고할 회원 ID") @PathVariable userId: Long,
        @Parameter(description = "유저 ID") @RequestHeader("X-User-Id") reporterId: Long,
        @RequestBody request: ReportCreateRequest,
    ): ReportCreateResponse {
        return reportApplication.reportUser(userId, reporterId, request)
    }
}
