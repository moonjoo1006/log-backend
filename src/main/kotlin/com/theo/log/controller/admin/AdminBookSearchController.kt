package com.theo.log.controller.admin

import com.theo.log.application.BookSearchApplication
import com.theo.log.controller.response.BookSearchResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@Tag(name = "Admin - Book", description = "어드민 도서 검색 API (Kakao)")
@RestController
@RequestMapping("/admin/books")
class AdminBookSearchController(
    val bookSearchApplication: BookSearchApplication,
) {

    @Operation(summary = "도서 검색", description = "Kakao 책 검색 API로 도서를 검색한다. 검색 결과를 콘텐츠로 등록하기 위한 용도.")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "검색 성공"),
    )
    @GetMapping("/search")
    fun search(
        @Parameter(description = "검색어") @RequestParam query: String,
        @Parameter(description = "페이지 번호 (1~50)") @RequestParam(defaultValue = "1") page: Int,
        @Parameter(description = "페이지 크기 (1~50)") @RequestParam(defaultValue = "10") size: Int,
        @Parameter(description = "정렬: accuracy(정확도순), latest(최신순)") @RequestParam(required = false) sort: String?,
    ): BookSearchResponse {
        return bookSearchApplication.searchBooks(query, page, size, sort)
    }
}
