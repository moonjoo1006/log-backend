package com.theo.log.controller.admin

import com.theo.log.application.TagApplication
import com.theo.log.controller.request.TagRequest
import com.theo.log.controller.response.AdminTagListItemResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.validation.Valid
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@Tag(name = "Admin - Tag", description = "어드민 태그 API")
@RestController
@RequestMapping("/admin/tags")
class AdminTagController(
    val tagApplication: TagApplication,
) {

    @Operation(summary = "태그 목록 조회 (어드민)", description = "이름순으로 전부 반환한다. contentCount 는 그 태그가 붙은 책 수다.")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
    )
    @GetMapping
    fun getTags(): List<AdminTagListItemResponse> {
        return tagApplication.getAdminTags()
    }

    @Operation(summary = "태그 등록 (어드민)", description = "앞뒤 공백은 지우고 저장한다. 같은 이름의 태그가 있으면 409를 반환한다.")
    @ApiResponses(
        ApiResponse(responseCode = "201", description = "등록 성공"),
        ApiResponse(responseCode = "400", description = "빈 이름 또는 32자 초과"),
        ApiResponse(responseCode = "409", description = "이미 등록된 태그"),
    )
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    fun createTag(
        @Valid @RequestBody request: TagRequest,
    ): AdminTagListItemResponse {
        return tagApplication.createTag(request)
    }

    @Operation(summary = "태그 이름 변경 (어드민)", description = "이 태그가 붙은 모든 책에 바로 반영된다. 다른 태그와 이름이 같으면 409를 반환한다.")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "변경 성공"),
        ApiResponse(responseCode = "400", description = "빈 이름 또는 32자 초과"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 태그"),
        ApiResponse(responseCode = "409", description = "이미 등록된 태그"),
    )
    @PutMapping("/{tagId}")
    fun updateTag(
        @Parameter(description = "태그 ID") @PathVariable tagId: Long,
        @Valid @RequestBody request: TagRequest,
    ): AdminTagListItemResponse {
        return tagApplication.updateTag(tagId, request)
    }

    @Operation(summary = "태그 삭제 (어드민)", description = "책에 붙어 있어도 삭제하며, 책과의 연결도 함께 지운다.")
    @ApiResponses(
        ApiResponse(responseCode = "204", description = "삭제 성공"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 태그"),
    )
    @DeleteMapping("/{tagId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun deleteTag(
        @Parameter(description = "태그 ID") @PathVariable tagId: Long,
    ) {
        tagApplication.deleteTag(tagId)
    }
}
