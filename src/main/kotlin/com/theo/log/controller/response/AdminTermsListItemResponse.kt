package com.theo.log.controller.response

import com.theo.log.domain.common.TermsStatus
import java.time.LocalDateTime

data class AdminTermsListItemResponse(
    val id: Long,
    val content: String,
    val url: String?,
    val required: Boolean,
    val startedAt: LocalDateTime,
    val endedAt: LocalDateTime,
    val sequence: Int,
    val status: TermsStatus,
    // 상태가 ACTIVE 이고 지금이 기간 안이면 true. 가입 화면(GET /terms)에 지금 나가는지와 같다.
    val exposed: Boolean,
    val createdAt: LocalDateTime,
)
