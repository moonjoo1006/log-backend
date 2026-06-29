package com.theo.log.controller.response

import com.theo.log.domain.common.UserStatus

data class UserCheckResponse(
    val registered: Boolean,
    val userId: Long?,
    val status: UserStatus?,
)