package com.theo.log.controller.request

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Size

/** 태그 등록·이름 변경. 앞뒤 공백은 지우고 저장한다. */
data class TagRequest(
    @field:NotBlank
    @field:Size(max = 32)
    val name: String,
)
