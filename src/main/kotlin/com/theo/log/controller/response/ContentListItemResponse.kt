package com.theo.log.controller.response

import com.theo.log.domain.common.CategoryType
import java.time.LocalDateTime

data class ContentListItemResponse(
    val id: Long,
    val categoryType: CategoryType,
    val title: String,
    val coverImageUrl: String?,
    val author: String?,
    val publisher: String?,
    val isbn: String?,
    val director: String?,
    val runtimeMinutes: Int?,
    val createdAt: LocalDateTime,
    val tags: List<TagResponse>,
)
