package com.theo.log.controller.request

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size
import java.time.LocalDateTime

/** 약관 수정. 필수 여부와 사용 상태는 여기서 바꾸지 않는다. */
data class TermsUpdateRequest(
    @field:NotBlank
    @field:Size(max = 128)
    val title: String,
    @field:Size(max = 512)
    val url: String? = null,
    val startedAt: LocalDateTime,
    val endedAt: LocalDateTime,
    val sequence: Int = 0,
)
