package com.theo.log.controller.response

import com.theo.log.domain.common.UserStatus

data class UserInfoResponse(
    val id: Long,
    val appUserId: Long,
    val nickname: String,
    val email: String?,
    val profileImageUrl: String?,
    val status: UserStatus,
)
