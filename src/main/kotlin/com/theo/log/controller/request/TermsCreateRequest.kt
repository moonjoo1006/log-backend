package com.theo.log.controller.request

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.LocalDateTime

/** 약관 등록. 문구를 바꿀 때도 새로 등록하고 옛 약관은 사용안함으로 돌린다. */
data class TermsCreateRequest(
    @field:NotBlank
    @field:Size(max = 128)
    val content: String,
    @field:Size(max = 512)
    val url: String? = null,
    val required: Boolean,
    val startedAt: LocalDateTime,
    val endedAt: LocalDateTime,
    val sequence: Int = 0,
)
