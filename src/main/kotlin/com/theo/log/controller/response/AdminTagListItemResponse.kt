package com.theo.log.controller.response

import java.time.LocalDateTime

data class AdminTagListItemResponse(
    val id: Long,
    val name: String,
    /** 이 태그가 붙은 책 수. 삭제 확인창에 쓴다. */
    val contentCount: Long,
    val createdAt: LocalDateTime,
)
