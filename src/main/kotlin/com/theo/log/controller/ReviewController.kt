package com.theo.log.controller

import com.theo.log.application.ReviewApplication
import com.theo.log.controller.request.ReviewCreateRequest
import com.theo.log.controller.response.DraftReviewResponse
import com.theo.log.controller.response.MyContentReviewResponse
import com.theo.log.controller.response.MyReviewResponse
import com.theo.log.controller.response.ReviewLikeResponse
import com.theo.log.controller.response.ReviewSubmitResponse
import com.theo.log.controller.response.ReviewWritePageResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@Tag(name = "Review", description = "리뷰 API")
@RestController
@RequestMapping("/reviews")
class ReviewController(
    val reviewApplication: ReviewApplication,
) {

    @Operation(summary = "작성중인 리뷰 목록 조회", description = "임시저장 상태의 내 리뷰 목록 조회")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
    )
    @GetMapping("/drafts")
    fun getDraftReviews(
        @Parameter(description = "유저 ID") @RequestHeader("X-User-Id") userId: Long,
    ): List<DraftReviewResponse> {
        return reviewApplication.getDraftReviews(userId)
    }

    @Operation(summary = "내 리뷰 목록 조회", description = "내가 작성 완료한 리뷰 목록 조회")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
    )
    @GetMapping("/my")
    fun getMyReviews(
        @Parameter(description = "유저 ID") @RequestHeader("X-User-Id") userId: Long,
    ): List<MyReviewResponse> {
        return reviewApplication.getMyReviews(userId)
    }

    @Operation(summary = "콘텐츠별 내 리뷰 조회", description = "특정 콘텐츠에 내가 작성한 리뷰(DRAFT/PUBLISHED) 조회. 없으면 204 반환")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
        ApiResponse(responseCode = "204", description = "작성한 리뷰 없음"),
    )
    @GetMapping("/contents/{contentId}/my")
    fun getMyReviewByContent(
        @Parameter(description = "유저 ID") @RequestHeader("X-User-Id") userId: Long,
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
    ): ResponseEntity<MyContentReviewResponse> {
        val response = reviewApplication.getMyReviewByContent(userId, contentId)
        return if (response != null) ResponseEntity.ok(response)
        else ResponseEntity.noContent().build()
    }

    @Operation(summary = "리뷰 작성 페이지 조회", description = "책 정보·D-Day·기존 임시저장 데이터 반환")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
    )
    @GetMapping("/contents/{contentId}/write")
    fun getWritePage(
        @Parameter(description = "유저 ID") @RequestHeader("X-User-Id") userId: Long,
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
    ): ReviewWritePageResponse {
        return reviewApplication.getWritePage(userId, contentId)
    }

    @Operation(summary = "리뷰 임시저장", description = "리뷰를 DRAFT 상태로 upsert. 없으면 생성, 있으면 덮어씀")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "임시저장 성공"),
    )
    @PutMapping("/contents/{contentId}/draft")
    fun saveDraft(
        @Parameter(description = "유저 ID") @RequestHeader("X-User-Id") userId: Long,
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
        @Valid @RequestBody request: ReviewCreateRequest,
    ): ReviewSubmitResponse {
        return reviewApplication.saveReview(userId, contentId, request, asDraft = true)
    }

    @Operation(summary = "리뷰 작성 완료", description = "리뷰를 PUBLISHED 상태로 upsert. 한줄평·별점 필수")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "작성 완료"),
    )
    @PutMapping("/contents/{contentId}")
    fun submitReview(
        @Parameter(description = "유저 ID") @RequestHeader("X-User-Id") userId: Long,
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
        @Valid @RequestBody request: ReviewCreateRequest,
    ): ReviewSubmitResponse {
        return reviewApplication.saveReview(userId, contentId, request, asDraft = false)
    }

    @Operation(summary = "리뷰 좋아요 선택/취소", description = "좋아요가 없으면 추가, 있으면 취소 (토글)")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "처리 성공"),
    )
    @PostMapping("/{reviewId}/like")
    fun toggleLike(
        @Parameter(description = "리뷰 ID") @PathVariable reviewId: Long,
        @Parameter(description = "유저 ID") @RequestHeader("X-User-Id") userId: Long,
    ): ReviewLikeResponse {
        return reviewApplication.toggleLike(userId, reviewId)
    }
}
