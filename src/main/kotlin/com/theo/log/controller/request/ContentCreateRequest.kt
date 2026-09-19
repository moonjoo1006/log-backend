package com.theo.log.controller.request

import com.theo.log.domain.common.CategoryType
import jakarta.validation.constraints.NotBlank
import java.time.LocalDateTime

data class ContentCreateRequest(
    val categoryType: CategoryType,
    @field:NotBlank
    val title: String,
    // 노출 기간. 콘텐츠 등록과 동시에 스케줄을 만든다.
    val startedAt: LocalDateTime,
    val endedAt: LocalDateTime,
    val memo: String? = null,
    val description: String? = null,
    val coverImageUrl: String? = null,
    val purchaseUrl: String? = null,
    // 책 전용
    val author: String? = null,
    val publisher: String? = null,
    val isbn: String? = null,
    // 영화 전용
    val director: String? = null,
    val runtimeMinutes: Int? = null,
)
