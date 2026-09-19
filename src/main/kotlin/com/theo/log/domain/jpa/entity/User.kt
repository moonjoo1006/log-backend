package com.theo.log.domain.jpa.entity

import com.theo.log.domain.common.BaseTimeEntity
import com.theo.log.domain.common.UserStatus
import jakarta.persistence.*

@Entity
@Table(name = "users")
class User(
    @Column(nullable = false, unique = true)
    val appUserId: Long,

    @Column(nullable = false, length = 32)
    var nickname: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    var status: UserStatus,

    @Column(length = 32)
    var email: String? = null,

    @Column(length = 512)
    var profileImageUrl: String? = null,

) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    fun reJoin(nickname: String, email: String?, profileImageUrl: String?) {
        this.nickname = nickname
        this.email = email
        this.profileImageUrl = profileImageUrl
        this.status = UserStatus.JOIN
    }

    /** null인 항목은 기존 값을 유지한다. */
    fun updateProfile(nickname: String?, profileImageUrl: String?) {
        nickname?.let { this.nickname = it }
        profileImageUrl?.let { this.profileImageUrl = it }
    }

    fun withdraw() {
        this.status = UserStatus.WITHDRAW
        this.email = null
        this.profileImageUrl = null
        this.nickname = "탈퇴한 회원"
    }
}