package com.theo.log.application

import com.theo.log.controller.request.UserUpdateRequest
import com.theo.log.domain.common.UserStatus
import com.theo.log.domain.exception.BusinessException
import com.theo.log.domain.exception.ErrorCode
import com.theo.log.domain.jpa.entity.User
import com.theo.log.domain.jpa.service.TermsAgreementService
import com.theo.log.domain.jpa.service.TermsService
import com.theo.log.domain.jpa.service.UserService
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class UserApplicationTest {

    private val userService = mock(UserService::class.java)
    private val userApplication = UserApplication(
        userService = userService,
        termsAgreementService = mock(TermsAgreementService::class.java),
        termsService = mock(TermsService::class.java),
    )

    private fun givenUser(status: UserStatus = UserStatus.JOIN) = User(
        appUserId = 1001L,
        nickname = "기존닉네임",
        status = status,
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

    @Test
    fun `탈퇴하면 상태가 WITHDRAW로 바뀌고 개인정보가 마스킹된다`() {
        val user = givenUser()

        userApplication.withdraw(1L)

        assertEquals(UserStatus.WITHDRAW, user.status)
        assertNull(user.email)
        assertNull(user.profileImageUrl)
        assertEquals("탈퇴한 회원", user.nickname)
    }

    @Test
    fun `이미 탈퇴한 유저가 다시 탈퇴를 요청하면 ALREADY_WITHDRAWN 예외가 발생한다`() {
        givenUser(status = UserStatus.WITHDRAW)

        val e = assertFailsWith<BusinessException> { userApplication.withdraw(1L) }

        assertEquals(ErrorCode.ALREADY_WITHDRAWN, e.errorCode)
    }
}
