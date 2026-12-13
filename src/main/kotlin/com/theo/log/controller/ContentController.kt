package com.theo.log.controller

import com.theo.log.application.ContentApplication
import com.theo.log.application.ReviewApplication
import com.theo.log.controller.response.ContentDetailResponse
import com.theo.log.controller.response.ContentLikeResponse
import com.theo.log.controller.response.ContentLikesResponse
import com.theo.log.controller.response.ContentListItemResponse
import com.theo.log.controller.response.ContentReviewStatusResponse
import com.theo.log.controller.response.ContentStatsResponse
import com.theo.log.controller.response.LatestBestReviewResponse
import com.theo.log.controller.response.ReviewListItemResponse
import com.theo.log.domain.common.CategoryType
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.data.domain.Page
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@Tag(name = "Content", description = "콘텐츠 API")
@RestController
@RequestMapping("/contents")
class ContentController(
    val contentApplication: ContentApplication,
    val reviewApplication: ReviewApplication,
) {

    @Operation(summary = "콘텐츠 목록 조회", description = "콘텐츠 목록을 ID 내림차순으로 페이지네이션 조회. category, keyword(제목)로 필터 가능")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
    )
    @GetMapping
    fun getContents(
        @Parameter(description = "카테고리 필터 (BOOK, MOVIE)") @RequestParam(required = false) category: CategoryType?,
        @Parameter(description = "제목 검색어") @RequestParam(required = false) keyword: String?,
        @Parameter(description = "페이지 번호 (0부터 시작)") @RequestParam(defaultValue = "0") page: Int,
        @Parameter(description = "페이지 크기") @RequestParam(defaultValue = "20") size: Int,
    ): Page<ContentListItemResponse> {
        return contentApplication.getContents(category, keyword, page, size)
    }

    @Operation(summary = "콘텐츠 상세 조회", description = "콘텐츠 기본 정보 + 통계(평점, 리뷰 수, 좋아요 수)를 한 번에 반환")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 콘텐츠"),
    )
    @GetMapping("/{contentId}")
    fun getDetail(
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
    ): ContentDetailResponse {
        return contentApplication.getDetail(contentId)
    }

    @Operation(summary = "콘텐츠 통계 조회", description = "리뷰 수, 좋아요 수, 평균 평점 조회")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
    )
    @GetMapping("/{contentId}/stats")
    fun getStats(
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
    ): ContentStatsResponse {
        return contentApplication.getStats(contentId)
    }

    @Operation(summary = "콘텐츠 좋아요 선택/취소", description = "좋아요가 없으면 추가, 있으면 취소 (토글)")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "처리 성공"),
    )
    @PostMapping("/{contentId}/like")
    fun toggleLike(
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
        @Parameter(description = "유저 ID") @RequestHeader("X-User-Id") userId: Long,
    ): ContentLikeResponse {
        return contentApplication.toggleLike(userId, contentId)
    }

    @Operation(summary = "콘텐츠 좋아요 여부 복수 조회", description = "여러 콘텐츠에 대해 해당 유저의 좋아요 여부를 한 번에 조회. 응답 likes는 contentId를 키, 좋아요 여부를 값으로 하는 맵")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
    )
    @GetMapping("/likes")
    fun getLikeStatuses(
        @Parameter(description = "콘텐츠 ID 목록") @RequestParam contentIds: List<Long>,
        @Parameter(description = "유저 ID") @RequestHeader("X-User-Id") userId: Long,
    ): ContentLikesResponse {
        return contentApplication.getLikeStatuses(userId, contentIds)
    }

    @Operation(summary = "콘텐츠 좋아요 여부 조회", description = "해당 유저가 콘텐츠에 좋아요를 눌렀는지 조회")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
    )
    @GetMapping("/{contentId}/like")
    fun getLikeStatus(
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
        @Parameter(description = "유저 ID") @RequestHeader("X-User-Id") userId: Long,
    ): ContentLikeResponse {
        return contentApplication.getLikeStatus(userId, contentId)
    }

    @Operation(summary = "콘텐츠 리뷰 작성 상태 조회", description = "작성 완료 또는 임시저장된 리뷰가 있는지 조회. exists=false면 작성하기, true면 수정하기 버튼 노출")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
    )
    @GetMapping("/{contentId}/review-status")
    fun getReviewStatus(
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
        @Parameter(description = "유저 ID") @RequestHeader("X-User-Id") userId: Long,
    ): ContentReviewStatusResponse {
        return contentApplication.getReviewStatus(userId, contentId)
    }

    @Operation(summary = "콘텐츠 리뷰 목록 조회", description = "해당 콘텐츠의 작성 완료된 리뷰 목록을 ID 내림차순으로 페이지네이션 조회. 각 리뷰에 감명깊은 문구, 질의응답 포함")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
    )
    @GetMapping("/{contentId}/reviews")
    fun getReviews(
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
        @Parameter(description = "페이지 번호 (0부터 시작)") @RequestParam(defaultValue = "0") page: Int,
        @Parameter(description = "페이지 크기") @RequestParam(defaultValue = "20") size: Int,
        @Parameter(description = "유저 ID (없으면 isLiked=false)") @RequestHeader(value = "X-User-Id", required = false) userId: Long?,
    ): Page<ReviewListItemResponse> {
        return reviewApplication.getReviews(userId, contentId, page, size)
    }

    @Operation(
        summary = "콘텐츠 베스트 리뷰 조회",
        description = "노출 기간이 끝난 뒤 어드민이 선정한 베스트 리뷰를 반환한다. 동점이면 여러 개이고, 선정 전이면 빈 목록이다. " +
            "리뷰 목록(GET /contents/{contentId}/reviews)과 같은 형식이며 그 목록에도 isBest 로 표시된다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
    )
    @GetMapping("/{contentId}/reviews/best")
    fun getBestReviews(
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
        @Parameter(description = "유저 ID (없으면 isLiked=false)") @RequestHeader(value = "X-User-Id", required = false) userId: Long?,
    ): List<ReviewListItemResponse> {
        return reviewApplication.getBestReviews(userId, contentId)
    }

    @Operation(
        summary = "최신 베스트 리뷰 공지 조회 (팝업)",
        description = "베스트 리뷰가 선정된 콘텐츠 중 노출 기간이 가장 최근에 끝난 회차의 베스트 리뷰를 반환한다. 없으면 204. " +
            "한 번만 띄우는 처리는 프론트가 한다: 마지막으로 본 contentId 를 저장해 두고, 응답의 contentId 가 다를 때만 팝업을 띄운다. " +
            "각 리뷰의 isMine 으로 내가 쓴 리뷰인지 구분한다(X-User-Id 가 없으면 모두 false).",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
        ApiResponse(responseCode = "204", description = "보여줄 베스트 리뷰 없음"),
    )
    @GetMapping("/best-reviews/latest")
    fun getLatestBestReviews(
        @Parameter(description = "유저 ID (없으면 isLiked·isMine=false)") @RequestHeader(value = "X-User-Id", required = false) userId: Long?,
    ): ResponseEntity<LatestBestReviewResponse> {
        val response = reviewApplication.getLatestBestReviews(userId)
        return if (response != null) ResponseEntity.ok(response)
        else ResponseEntity.noContent().build()
    }
}