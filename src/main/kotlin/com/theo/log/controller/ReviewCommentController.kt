package com.theo.log.controller

import com.theo.log.application.ReviewCommentApplication
import com.theo.log.controller.request.ReviewCommentCreateRequest
import com.theo.log.controller.response.ReviewCommentLikeResponse
import com.theo.log.controller.response.ReviewCommentResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.data.domain.Page
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@Tag(name = "ReviewComment", description = "리뷰 댓글 API")
@RestController
@RequestMapping("/reviews")
class ReviewCommentController(
    val reviewCommentApplication: ReviewCommentApplication,
) {

    @Operation(summary = "리뷰 댓글 목록 조회", description = "리뷰에 달린 댓글 목록을 최신순으로 페이지네이션 조회")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
    )
    @GetMapping("/{reviewId}/comments")
    fun getComments(
        @Parameter(description = "리뷰 ID") @PathVariable reviewId: Long,
        @Parameter(description = "페이지 번호 (0부터 시작)") @RequestParam(defaultValue = "0") page: Int,
        @Parameter(description = "페이지 크기") @RequestParam(defaultValue = "20") size: Int,
    ): Page<ReviewCommentResponse> {
        return reviewCommentApplication.getComments(reviewId, page, size)
    }

    @Operation(summary = "리뷰 댓글 작성", description = "리뷰에 댓글을 작성")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "작성 성공"),
    )
    @PostMapping("/{reviewId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    fun createComment(
        @Parameter(description = "리뷰 ID") @PathVariable reviewId: Long,
        @Parameter(description = "유저 ID") @RequestHeader("X-User-Id") userId: Long,
        @RequestBody request: ReviewCommentCreateRequest,
    ): ReviewCommentResponse {
        return reviewCommentApplication.createComment(reviewId, userId, request)
    }

    @Operation(summary = "리뷰 댓글 삭제", description = "댓글 작성자 본인이거나 해당 리뷰의 작성자만 삭제 가능")
    @ApiResponses(
        ApiResponse(responseCode = "204", description = "삭제 성공"),
        ApiResponse(responseCode = "403", description = "삭제 권한 없음"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 댓글"),
    )
    @DeleteMapping("/comments/{commentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteComment(
        @Parameter(description = "댓글 ID") @PathVariable commentId: Long,
        @Parameter(description = "유저 ID") @RequestHeader("X-User-Id") userId: Long,
    ) {
        reviewCommentApplication.deleteComment(userId, commentId)
    }

    @Operation(summary = "댓글 좋아요 선택/취소", description = "좋아요가 없으면 추가, 있으면 취소 (토글)")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "처리 성공"),
    )
    @PostMapping("/comments/{commentId}/like")
    fun toggleCommentLike(
        @Parameter(description = "댓글 ID") @PathVariable commentId: Long,
        @Parameter(description = "유저 ID") @RequestHeader("X-User-Id") userId: Long,
    ): ReviewCommentLikeResponse {
        return reviewCommentApplication.toggleLike(userId, commentId)
    }
}
