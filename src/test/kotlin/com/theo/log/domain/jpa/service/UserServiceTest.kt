package com.theo.log.domain.jpa.service

import com.theo.log.domain.jpa.repository.UserRepository
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort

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
}
