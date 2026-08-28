package com.theo.log.application

import com.theo.log.controller.request.UserUpdateRequest
import com.theo.log.domain.common.UserStatus
import com.theo.log.domain.jpa.entity.User
import com.theo.log.domain.jpa.service.TermsAgreementService
import com.theo.log.domain.jpa.service.TermsService
import com.theo.log.domain.jpa.service.UserService
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import kotlin.test.assertEquals

class UserApplicationTest {

    private val userService = mock(UserService::class.java)
    private val userApplication = UserApplication(
        userService = userService,
        termsAgreementService = mock(TermsAgreementService::class.java),
        termsService = mock(TermsService::class.java),
    )

    private fun givenUser() = User(
        appUserId = 1001L,
        nickname = "기존닉네임",
        status = UserStatus.JOIN,
        email = "theo@example.com",
        profileImageUrl = "https://example.com/old.jpg",
    ).also { given(userService.getById(1L)).willReturn(it) }

    @Test
    fun `닉네임과 프로필 이미지를 함께 변경한다`() {
        val user = givenUser()

        val response = userApplication.updateMe(
            1L,
            UserUpdateRequest(nickname = "새닉네임", profileImageUrl = "https://example.com/new.jpg"),
        )

        assertEquals("새닉네임", user.nickname)
        assertEquals("https://example.com/new.jpg", user.profileImageUrl)
        assertEquals("새닉네임", response.nickname)
        assertEquals("https://example.com/new.jpg", response.profileImageUrl)
    }

    @Test
    fun `프로필 이미지만 보내면 닉네임은 유지된다`() {
        val user = givenUser()

        val response = userApplication.updateMe(
            1L,
            UserUpdateRequest(profileImageUrl = "https://example.com/new.jpg"),
        )

        assertEquals("기존닉네임", user.nickname)
        assertEquals("https://example.com/new.jpg", response.profileImageUrl)
    }

    @Test
    fun `닉네임만 보내면 프로필 이미지는 유지된다`() {
        val user = givenUser()

        val response = userApplication.updateMe(1L, UserUpdateRequest(nickname = "새닉네임"))

        assertEquals("https://example.com/old.jpg", user.profileImageUrl)
        assertEquals("새닉네임", response.nickname)
        assertEquals("https://example.com/old.jpg", response.profileImageUrl)
    }
}
