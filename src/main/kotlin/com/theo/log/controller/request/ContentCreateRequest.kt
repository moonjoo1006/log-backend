package com.theo.log.controller.request

import com.theo.log.domain.common.CategoryType
import jakarta.validation.constraints.NotBlank

/** 콘텐츠 등록. 노출 기간은 여기서 받지 않고 스케줄 설정(PUT /admin/contents/{id}/schedule)으로 따로 지정한다. */
data class ContentCreateRequest(
    val categoryType: CategoryType,
    @field:NotBlank
    val title: String,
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
