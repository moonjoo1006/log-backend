package com.theo.log.controller.response

import com.theo.log.domain.common.CategoryType

data class ContentDetailResponse(
    val id: Long,
    val categoryType: CategoryType,
    val title: String,
    val description: String?,
    val coverImageUrl: String?,
    val purchaseUrl: String?,
    val author: String?,
    val publisher: String?,
    val isbn: String?,
    val director: String?,
    val runtimeMinutes: Int?,
    val reviewCount: Long,
    val likeCount: Long,
    val averageRating: Double?,
    val tags: List<TagResponse>,
)
