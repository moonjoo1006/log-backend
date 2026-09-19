package com.theo.log.controller

import com.theo.log.application.UserApplication
import com.theo.log.controller.request.UserSignUpRequest
import com.theo.log.controller.request.UserUpdateRequest
import com.theo.log.controller.response.UserCheckResponse
import com.theo.log.controller.response.UserInfoResponse
import com.theo.log.controller.response.UserSignUpResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestHeader
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@Tag(name = "User", description = "유저 API")
@RestController
@RequestMapping("/users")
class UserController(
    val userApplication: UserApplication,
) {

    @Operation(summary = "회원가입", description = "신규 가입 또는 탈퇴 유저 재가입 처리")
    @ApiResponses(
        ApiResponse(responseCode = "201", description = "가입 성공"),
        ApiResponse(responseCode = "409", description = "이미 가입된 유저"),
    )
    @PostMapping("/sign-up")
    @ResponseStatus(HttpStatus.CREATED)
    fun signUp(@RequestBody request: UserSignUpRequest): UserSignUpResponse {
        return userApplication.signUp(request)
    }

    @Operation(summary = "내 정보 조회", description = "X-User-Id로 로그인 유저 본인 정보를 조회합니다.")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 유저"),
    )
    @GetMapping("/me")
    fun getMe(
        @RequestHeader("X-User-Id") userId: Long,
    ): UserInfoResponse {
        return userApplication.getMe(userId)
    }

    @Operation(
        summary = "내 정보 변경",
        description = "X-User-Id로 로그인 유저 본인의 닉네임·프로필 이미지를 변경합니다. " +
            "보낸 항목만 변경되며, 생략하거나 null이면 기존 값을 유지합니다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "변경 성공"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 유저"),
    )
    @PatchMapping("/me")
    fun updateMe(
        @RequestHeader("X-User-Id") userId: Long,
        @RequestBody request: UserUpdateRequest,
    ): UserInfoResponse {
        return userApplication.updateMe(userId, request)
    }

    @Operation(summary = "회원 탈퇴", description = "X-User-Id로 로그인 유저 본인을 탈퇴 처리합니다(소프트 삭제).")
    @ApiResponses(
        ApiResponse(responseCode = "204", description = "탈퇴 성공"),
        ApiResponse(responseCode = "404", description = "존재하지 않는 유저"),
        ApiResponse(responseCode = "409", description = "이미 탈퇴한 유저"),
    )
    @DeleteMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun withdraw(
        @RequestHeader("X-User-Id") userId: Long,
    ) {
        userApplication.withdraw(userId)
    }

    @Operation(summary = "가입 여부 확인", description = "appUserId로 앱 가입 여부를 확인합니다.")
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
    )
    @GetMapping("/check")
    fun check(
        @RequestHeader("appUserId") appUserId: Long,
    ): UserCheckResponse {
        return userApplication.check(appUserId)
    }
}