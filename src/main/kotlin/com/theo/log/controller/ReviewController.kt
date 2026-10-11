package com.theo.log.controller

import com.theo.log.application.ReviewApplication
import com.theo.log.controller.request.ReviewCreateRequest
import com.theo.log.controller.response.DraftReviewResponse
import com.theo.log.controller.response.MyContentReviewResponse
import com.theo.log.controller.response.MyReviewResponse
import com.theo.log.controller.response.ReviewDetailResponse
import com.theo.log.controller.response.ReviewLikeResponse
import com.theo.log.controller.response.ReviewSubmitResponse
import com.theo.log.controller.response.ReviewWritePageResponse
import com.theo.log.controller.response.UserReviewResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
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

    @Operation(
        summary = "특정 유저 리뷰 목록 조회",
        description = "특정 유저가 작성 완료(PUBLISHED)한 리뷰 목록 조회. X-User-Id가 있으면 조회자의 isLiked 반영",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
    )
    @GetMapping("/users/{userId}")
    fun getUserReviews(
        @Parameter(description = "조회 대상 유저 ID") @PathVariable userId: Long,
        @Parameter(description = "조회자 유저 ID") @RequestHeader(value = "X-User-Id", required = false) viewerId: Long?,
    ): List<UserReviewResponse> {
        return reviewApplication.getUserReviews(viewerId, userId)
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

    @Operation(summary = "리뷰 작성 페이지 조회", description = "책 정보·D-Day·어드민이 지정한 추천 질문·기존 임시저장 데이터 반환")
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

    @Operation(summary = "리뷰 임시저장", description = "리뷰를 DRAFT 상태로 저장. 없으면 생성, 있으면 덮어씀. 필수값 검증 없음")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "임시저장 성공"),
    )
    @PutMapping("/contents/{contentId}/draft")
    fun saveDraft(
        @Parameter(description = "유저 ID") @RequestHeader("X-User-Id") userId: Long,
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
        @Valid @RequestBody request: ReviewCreateRequest,
    ): ReviewSubmitResponse {
        return reviewApplication.saveDraft(userId, contentId, request)
    }

    @Operation(summary = "리뷰 발행 및 수정", description = "리뷰를 PUBLISHED 상태로 저장. 최초 발행과 발행 후 수정을 모두 처리. 한줄평·별점 필수")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "발행 성공"),
    )
    @PutMapping("/contents/{contentId}/publish")
    fun publishReview(
        @Parameter(description = "유저 ID") @RequestHeader("X-User-Id") userId: Long,
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
        @Valid @RequestBody request: ReviewCreateRequest,
    ): ReviewSubmitResponse {
        return reviewApplication.publishReview(userId, contentId, request)
    }

    @Operation(
        summary = "리뷰 단건 조회",
        description = "특정 리뷰를 상세 조회. 발행(PUBLISHED)된 리뷰는 누구나, 임시저장(DRAFT) 리뷰는 작성자 본인만 조회 가능. " +
            "X-User-Id가 있으면 isLiked 반영",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
        ApiResponse(responseCode = "404", description = "존재하지 않거나 조회 권한이 없는 리뷰"),
    )
    @GetMapping("/{reviewId}")
    fun getReview(
        @Parameter(description = "리뷰 ID") @PathVariable reviewId: Long,
        @Parameter(description = "유저 ID") @RequestHeader(value = "X-User-Id", required = false) userId: Long?,
    ): ReviewDetailResponse {
        return reviewApplication.getReview(userId, reviewId)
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

    @Operation(summary = "리뷰 삭제", description = "내가 작성한 리뷰를 삭제(하드 딜리트). 본인 리뷰만 가능")
    @ApiResponses(
        ApiResponse(responseCode = "204", description = "삭제 성공"),
        ApiResponse(responseCode = "403", description = "본인 리뷰가 아님"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 리뷰"),
    )
    @DeleteMapping("/{reviewId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteReview(
        @Parameter(description = "리뷰 ID") @PathVariable reviewId: Long,
        @Parameter(description = "유저 ID") @RequestHeader("X-User-Id") userId: Long,
    ) {
        reviewApplication.deleteReview(userId, reviewId)
    }
}
