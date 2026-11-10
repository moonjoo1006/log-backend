package com.theo.log.controller

import com.theo.log.application.UserApplication
import org.junit.jupiter.api.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.setup.MockMvcBuilders

class UserControllerTest {

    private val userApplication = mock(UserApplication::class.java)
    private val mockMvc = MockMvcBuilders.standaloneSetup(UserController(userApplication)).build()

    @Test
    fun `회원 탈퇴에 성공하면 200을 응답한다`() {
        mockMvc.delete("/users/me") {
            header("X-User-Id", 1L)
        }.andExpect {
            status { isOk() }
        }

        verify(userApplication).withdraw(1L)
    }
}
