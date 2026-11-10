package com.theo.log.domain.jpa.entity

import com.theo.log.domain.common.BaseTimeEntity
import com.theo.log.domain.common.UserStatus
import jakarta.persistence.*

@Entity
@Table(name = "users")
class User(
    /** 탈퇴 후 재가입하면 같은 appUserId로 새 행(새 id)이 생기므로 유니크가 아니다. */
    @Column(nullable = false)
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