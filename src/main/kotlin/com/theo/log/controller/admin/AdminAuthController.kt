package com.theo.log.controller.admin

import com.theo.log.application.AdminAuthApplication
import com.theo.log.config.AdminAuthInterceptor
import com.theo.log.controller.request.AdminLoginRequest
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import jakarta.servlet.http.HttpServletRequest
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@Tag(name = "Admin - Auth", description = "어드민 로그인 API")
@RestController
@RequestMapping("/admin/auth")
class AdminAuthController(
    val adminAuthApplication: AdminAuthApplication,
) {

    @Operation(
        summary = "어드민 로그인",
        description = "어드민 키가 맞으면 세션에 로그인 표시를 남긴다. 이후 요청은 세션 쿠키로 인증된다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "204", description = "로그인 성공"),
        ApiResponse(responseCode = "401", description = "어드민 키 불일치"),
    )
    @PostMapping("/login")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun login(@RequestBody request: AdminLoginRequest, httpRequest: HttpServletRequest) {
        adminAuthApplication.verify(request.key)
        httpRequest.getSession(true)
        // 로그인 전 세션 ID를 미리 심어 두는 공격(세션 고정)을 막기 위해 ID를 새로 발급한다.
        httpRequest.changeSessionId()
        httpRequest.session.setAttribute(AdminAuthInterceptor.SESSION_KEY, true)
    }

    @Operation(summary = "어드민 로그아웃", description = "세션을 폐기한다.")
    @ApiResponses(
        ApiResponse(responseCode = "204", description = "로그아웃 성공"),
    )
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun logout(httpRequest: HttpServletRequest) {
        httpRequest.getSession(false)?.invalidate()
    }

    @Operation(summary = "어드민 로그인 확인", description = "로그인 상태면 204, 아니면 401.")
    @ApiResponses(
        ApiResponse(responseCode = "204", description = "로그인 상태"),
        ApiResponse(responseCode = "401", description = "로그인 필요"),
    )
    @GetMapping("/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun me() {
        // 확인은 AdminAuthInterceptor 가 한다. 여기까지 왔으면 로그인 상태다.
    }
}
