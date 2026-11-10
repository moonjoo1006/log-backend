package com.theo.log.domain.jpa.service

import com.theo.log.domain.common.UserStatus
import com.theo.log.domain.jpa.repository.UserRepository
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class UserServiceTest {

    private val userRepository = mock(UserRepository::class.java)
    private val userService = UserService(userRepository)

    @Test
    fun `회원 목록은 최근 가입순(ID 내림차순)으로 조회한다`() {
        val expected = PageRequest.of(2, 20, Sort.by(Sort.Direction.DESC, "id"))
        given(userRepository.findAll(expected)).willReturn(PageImpl(emptyList()))

        userService.findUsers(2, 20)

        verify(userRepository).findAll(expected)
    }

    @Test
    fun `가입 시 닉네임 중복은 가입 상태 유저만 대상으로 본다`() {
        given(userRepository.existsByNicknameAndStatus("테오", UserStatus.JOIN)).willReturn(true)

        assertTrue(userService.isNicknameTaken("테오"))
    }

    @Test
    fun `수정 시 닉네임 중복은 본인을 제외한 가입 상태 유저만 대상으로 본다`() {
        given(userRepository.existsByNicknameAndStatusAndIdNot("테오", UserStatus.JOIN, 1L)).willReturn(false)

        assertFalse(userService.isNicknameTaken("테오", excludeUserId = 1L))
        verify(userRepository).existsByNicknameAndStatusAndIdNot("테오", UserStatus.JOIN, 1L)
    }
}
