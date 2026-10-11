package com.theo.log.config

import com.theo.log.domain.exception.BusinessException
import com.theo.log.domain.exception.ErrorCode
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.web.servlet.HandlerInterceptor

// 세션에 어드민 로그인 표시가 없으면 /admin 아래 요청을 401로 막는다. 적용 경로는 WebConfig 가 정한다.
class AdminAuthInterceptor : HandlerInterceptor {

    override fun preHandle(request: HttpServletRequest, response: HttpServletResponse, handler: Any): Boolean {
        val session = request.getSession(false)
        if (session?.getAttribute(SESSION_KEY) != true) {
            throw BusinessException(ErrorCode.ADMIN_UNAUTHORIZED)
        }
        return true
    }

    companion object {
        const val SESSION_KEY = "ADMIN_LOGGED_IN"
    }
}
