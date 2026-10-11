package com.theo.log.controller

import com.theo.log.application.AdminAuthApplication
import com.theo.log.config.AdminAuthInterceptor
import com.theo.log.controller.admin.AdminAuthController
import org.springframework.mock.web.MockHttpSession
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.servlet.handler.MappedInterceptor

class AdminAuthControllerTest {

    // WebConfig 와 같은 경로 규칙으로 인터셉터를 건다.
    private val mockMvc = MockMvcBuilders
        .standaloneSetup(AdminAuthController(AdminAuthApplication("secret")))
        .setControllerAdvice(GlobalExceptionHandler())
        .addInterceptors(MappedInterceptor(arrayOf("/admin/**"), arrayOf("/admin/auth/login"), AdminAuthInterceptor()))
        .build()

    @Test
    fun `로그인하지 않으면 어드민 API는 401이다`() {
        mockMvc.get("/admin/auth/me").andExpect {
            status { isUnauthorized() }
            jsonPath("$.code") { value("ADMIN_UNAUTHORIZED") }
        }
    }

    @Test
    fun `키가 틀리면 로그인은 401이고 세션이 생기지 않는다`() {
        mockMvc.post("/admin/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"key":"wrong"}"""
        }.andExpect {
            status { isUnauthorized() }
            jsonPath("$.code") { value("INVALID_ADMIN_KEY") }
            request { sessionAttributeDoesNotExist(AdminAuthInterceptor.SESSION_KEY) }
        }
    }

    @Test
    fun `로그인한 세션으로는 어드민 API에 접근할 수 있고 로그아웃하면 다시 401이다`() {
        val session = login()

        mockMvc.get("/admin/auth/me") { this.session = session }
            .andExpect { status { isNoContent() } }

        mockMvc.post("/admin/auth/logout") { this.session = session }
            .andExpect { status { isNoContent() } }

        mockMvc.get("/admin/auth/me") { this.session = session }
            .andExpect { status { isUnauthorized() } }
    }

    private fun login(): MockHttpSession =
        mockMvc.post("/admin/auth/login") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"key":"secret"}"""
        }.andExpect {
            status { isNoContent() }
        }.andReturn().request.session as MockHttpSession
}
