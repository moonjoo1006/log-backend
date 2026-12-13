package com.theo.log.domain.jpa.service

import com.theo.log.domain.common.UserStatus
import com.theo.log.domain.jpa.entity.User
import com.theo.log.domain.jpa.repository.UserRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UserService(val userRepository: UserRepository) {

    @Transactional
    fun save(user: User): User {
        return userRepository.save(user)
    }

    /** 탈퇴 후 재가입하면 같은 appUserId 행이 여러 건이므로 가장 최근 행을 돌려준다. */
    @Transactional(readOnly = true)
    fun findByAppUserId(appUserId: Long): User? {
        return userRepository.findFirstByAppUserIdOrderByIdDesc(appUserId)
    }

    /**
     * 가입 상태(JOIN)인 유저 중에 같은 닉네임이 있는지 본다. 탈퇴 회원은 모두 "탈퇴한 회원"으로 마스킹되므로 제외한다.
     * excludeUserId 를 주면 그 유저 본인은 빼고 본다(회원수정용).
     */
    @Transactional(readOnly = true)
    fun isNicknameTaken(nickname: String, excludeUserId: Long? = null): Boolean {
        return if (excludeUserId == null) {
            userRepository.existsByNicknameAndStatus(nickname, UserStatus.JOIN)
        } else {
            userRepository.existsByNicknameAndStatusAndIdNot(nickname, UserStatus.JOIN, excludeUserId)
        }
    }

    @Transactional(readOnly = true)
    fun getById(id: Long): User {
        return userRepository.findById(id).orElseThrow { NoSuchElementException("존재하지 않는 유저입니다.") }
    }

    @Transactional(readOnly = true)
    fun findAllByIds(ids: List<Long>): List<User> {
        if (ids.isEmpty()) return emptyList()
        return userRepository.findAllById(ids)
    }

    @Transactional(readOnly = true)
    fun findUsers(page: Int, size: Int): Page<User> {
        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"))
        return userRepository.findAll(pageable)
    }
}