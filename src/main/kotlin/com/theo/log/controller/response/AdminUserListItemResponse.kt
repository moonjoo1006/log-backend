package com.theo.log.controller.response

import com.theo.log.domain.common.UserStatus
import java.time.LocalDateTime

data class AdminUserListItemResponse(
    val id: Long,
    val appUserId: Long,
    /** 탈퇴한 회원은 "탈퇴한 회원"으로 바뀌어 있다. */
    val nickname: String,
    val status: UserStatus,
    /** 탈퇴한 회원은 null. */
    val email: String?,
    val profileImageUrl: String?,
    /** 가입 시각. 탈퇴 후 재가입하면 새 회원(새 id)으로 따로 집계된다. */
    val createdAt: LocalDateTime,
)
