package com.theo.log.domain.jpa.repository

import com.theo.log.domain.common.UserStatus
import com.theo.log.domain.jpa.entity.User
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface UserRepository : JpaRepository<User, Long> {

    fun findFirstByAppUserIdOrderByIdDesc(appUserId: Long): User?

    fun existsByNicknameAndStatus(nickname: String, status: UserStatus): Boolean

    fun existsByNicknameAndStatusAndIdNot(nickname: String, status: UserStatus, id: Long): Boolean
}