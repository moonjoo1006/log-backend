package com.theo.log.controller.admin

import com.theo.log.application.ContentApplication
import com.theo.log.application.ReviewApplication
import com.theo.log.controller.request.ContentCreateRequest
import com.theo.log.controller.request.ContentQuestionsUpdateRequest
import com.theo.log.controller.request.ContentTagsUpdateRequest
import com.theo.log.controller.request.PurchaseUrlUpdateRequest
import com.theo.log.controller.request.ScheduleStatusUpdateRequest
import com.theo.log.controller.request.ScheduleUpdateRequest
import com.theo.log.controller.response.AdminContentDetailResponse
import com.theo.log.controller.response.BestReviewSelectResponse
import com.theo.log.controller.response.AdminContentListItemResponse
import com.theo.log.controller.response.ContentCreateResponse
import com.theo.log.controller.response.ContentQuestionResponse
import com.theo.log.controller.response.ScheduleResponse
import com.theo.log.controller.response.TagResponse
import com.theo.log.domain.common.CategoryType
import com.theo.log.domain.common.SchedulePhase
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.data.domain.Page
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@Tag(name = "Admin - Content", description = "어드민 콘텐츠 API")
@RestController
@RequestMapping("/admin/contents")
class AdminContentController(
    val contentApplication: ContentApplication,
    val reviewApplication: ReviewApplication,
) {

    @Operation(
        summary = "콘텐츠 목록 조회 (어드민)",
        description = "노출 기간과 진행 상태를 함께 반환한다. 오늘 기준 진행중 → 예정 → 종료 → 미예약 순으로 정렬되며, " +
            "같은 상태 안에서는 시작일 내림차순이다. category, keyword(제목), phase(진행 상태)로 필터 가능.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
    )
    @GetMapping
    fun getContents(
        @Parameter(description = "카테고리 필터 (BOOK, MOVIE)") @RequestParam(required = false) category: CategoryType?,
        @Parameter(description = "제목 검색어") @RequestParam(required = false) keyword: String?,
        @Parameter(description = "진행 상태 필터 (ONGOING, UPCOMING, SUSPENDED, ENDED, NONE). 없으면 전체")
        @RequestParam(required = false) phase: SchedulePhase?,
        @Parameter(description = "페이지 번호 (0부터 시작)") @RequestParam(defaultValue = "0") page: Int,
        @Parameter(description = "페이지 크기") @RequestParam(defaultValue = "20") size: Int,
    ): Page<AdminContentListItemResponse> {
        return contentApplication.getAdminContents(category, keyword, phase, page, size)
    }

    @Operation(
        summary = "콘텐츠 등록",
        description = "책/영화를 콘텐츠로 등록한다. 노출 스케줄은 만들지 않으며(미예약), " +
            "노출 기간은 스케줄 설정 API로 따로 지정한다. ISBN이 이미 등록되어 있으면 409를 반환한다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "201", description = "등록 성공"),
        ApiResponse(responseCode = "409", description = "이미 등록된 ISBN"),
    )
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun create(
        @Valid @RequestBody request: ContentCreateRequest,
    ): ContentCreateResponse {
        return contentApplication.createContent(request)
    }

    @Operation(
        summary = "콘텐츠 상세 조회 (어드민)",
        description = "콘텐츠 정보와 노출 스케줄(기간·메모·진행 상태), 통계를 함께 반환한다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 콘텐츠"),
    )
    @GetMapping("/{contentId}")
    fun getDetail(
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
    ): AdminContentDetailResponse {
        return contentApplication.getAdminDetail(contentId)
    }

    @Operation(
        summary = "구매 링크 수정",
        description = "앱의 구매 버튼이 여는 링크(쿠팡 파트너스 등)를 바꾼다. purchaseUrl 을 null 로 보내면 링크를 지운다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "204", description = "수정 성공"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 콘텐츠"),
    )
    @PutMapping("/{contentId}/purchase-url")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun updatePurchaseUrl(
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
        @RequestBody request: PurchaseUrlUpdateRequest,
    ) {
        contentApplication.updatePurchaseUrl(contentId, request)
    }

    @Operation(
        summary = "노출 기간 설정",
        description = "노출 기간을 수정한다. 스케줄이 없는 콘텐츠면 새로 만든다. " +
            "다른 노출중 스케줄과 기간이 겹치면 409를 반환한다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "설정 성공"),
        ApiResponse(responseCode = "400", description = "종료일이 시작일보다 앞섬"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 콘텐츠"),
        ApiResponse(responseCode = "409", description = "기간이 겹치는 스케줄 존재"),
    )
    @PutMapping("/{contentId}/schedule")
    fun updateSchedule(
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
        @Valid @RequestBody request: ScheduleUpdateRequest,
    ): ScheduleResponse {
        return contentApplication.updateSchedule(contentId, request)
    }

    @Operation(
        summary = "노출 중단 / 재개",
        description = "status=OFF 면 노출을 중단하고, ON 이면 재개한다. " +
            "재개할 때는 중단된 사이에 다른 콘텐츠가 같은 기간을 가져갔을 수 있어 겹침을 다시 검사한다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "변경 성공"),
        ApiResponse(responseCode = "404", description = "노출 기간이 지정되지 않은 콘텐츠"),
        ApiResponse(responseCode = "409", description = "재개하려는 기간이 다른 스케줄과 겹침"),
    )
    @PatchMapping("/{contentId}/schedule/status")
    fun updateScheduleStatus(
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
        @Valid @RequestBody request: ScheduleStatusUpdateRequest,
    ): ScheduleResponse {
        return contentApplication.updateScheduleStatus(contentId, request)
    }

    @Operation(
        summary = "베스트 리뷰 선정",
        description = "노출 기간 안에 작성된 리뷰 중 기간 안에 받은 좋아요가 가장 많은 리뷰를 베스트로 선정한다. " +
            "동점이면 모두 선정하고, 기간 내 좋아요가 하나도 없으면 아무것도 선정하지 않는다(reviewIds 빈 목록). " +
            "다시 호출하면 기존 베스트를 지우고 다시 계산한다. 미처리 신고가 달린 리뷰는 후보에서 빠진다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "선정 성공"),
        ApiResponse(responseCode = "400", description = "노출 기간이 아직 끝나지 않음"),
        ApiResponse(responseCode = "404", description = "노출 기간이 지정되지 않은 콘텐츠"),
    )
    @PostMapping("/{contentId}/best-review")
    fun selectBestReviews(
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
    ): BestReviewSelectResponse {
        return reviewApplication.selectBestReviews(contentId)
    }

    @Operation(
        summary = "추천 질문 조회 (어드민)",
        description = "리뷰 작성 화면에 보여줄 이 책의 추천 질문을 노출 순서대로 반환한다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 콘텐츠"),
    )
    @GetMapping("/{contentId}/questions")
    fun getQuestions(
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
    ): List<ContentQuestionResponse> {
        return contentApplication.getQuestions(contentId)
    }

    @Operation(
        summary = "추천 질문 저장 (어드민)",
        description = "보낸 목록으로 이 책의 추천 질문을 통째로 바꾼다. 목록 순서가 노출 순서이고, 빈 목록이면 모두 지운다. " +
            "이미 작성된 리뷰의 질문은 리뷰에 복사돼 있어 바뀌지 않는다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "저장 성공"),
        ApiResponse(responseCode = "400", description = "빈 질문 또는 128자 초과"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 콘텐츠"),
    )
    @PutMapping("/{contentId}/questions")
    fun replaceQuestions(
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
        @RequestBody request: ContentQuestionsUpdateRequest,
    ): List<ContentQuestionResponse> {
        return contentApplication.replaceQuestions(contentId, request)
    }

    @Operation(
        summary = "책 태그 조회 (어드민)",
        description = "이 책에 붙은 태그를 붙인 순서대로 반환한다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 콘텐츠"),
    )
    @GetMapping("/{contentId}/tags")
    fun getTags(
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
    ): List<TagResponse> {
        return contentApplication.getTags(contentId)
    }

    @Operation(
        summary = "책 태그 저장 (어드민)",
        description = "보낸 태그 ID 목록으로 이 책의 태그를 통째로 바꾼다. 목록 순서가 노출 순서이고, 빈 목록이면 모두 뗀다. " +
            "중복 ID 는 한 번만 붙는다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "저장 성공"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 콘텐츠 또는 태그"),
    )
    @PutMapping("/{contentId}/tags")
    fun replaceTags(
        @Parameter(description = "콘텐츠 ID") @PathVariable contentId: Long,
        @RequestBody request: ContentTagsUpdateRequest,
    ): List<TagResponse> {
        return contentApplication.replaceTags(contentId, request)
    }
}
