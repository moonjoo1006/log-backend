package com.theo.log.controller.admin

import com.theo.log.application.UserApplication
import com.theo.log.controller.response.AdminUserListItemResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.data.domain.Page
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@Tag(name = "Admin - User", description = "어드민 회원 API")
@RestController
@RequestMapping("/admin/users")
class AdminUserController(
    val userApplication: UserApplication,
) {

    @Operation(
        summary = "회원 목록 조회 (어드민)",
        description = "최근 가입순(ID 내림차순)으로 페이지네이션 조회한다. 탈퇴한 회원도 포함되며 닉네임은 마스킹, 이메일·프로필 이미지는 null이다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
    )
    @GetMapping
    fun getUsers(
        @Parameter(description = "페이지 번호 (0부터 시작)") @RequestParam(defaultValue = "0") page: Int,
        @Parameter(description = "페이지 크기") @RequestParam(defaultValue = "20") size: Int,
    ): Page<AdminUserListItemResponse> {
        return userApplication.getAdminUsers(page, size)
    }
}
