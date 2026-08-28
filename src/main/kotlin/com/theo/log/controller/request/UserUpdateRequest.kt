package com.theo.log.controller.request

/** 보낸 필드만 변경된다. 생략하거나 null이면 기존 값을 유지한다. */
data class UserUpdateRequest(
    val nickname: String? = null,
    val profileImageUrl: String? = null,
)
