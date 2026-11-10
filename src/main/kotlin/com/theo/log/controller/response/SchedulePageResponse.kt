package com.theo.log.controller.response

import java.time.LocalDateTime

data class SchedulePageResponse(
    val scheduleId: Long,
    val contentId: Long,
    val title: String,
    val author: String?,
    val description: String?,
    val coverImageUrl: String?,
    val purchaseUrl: String?,
    val startedAt: LocalDateTime,
    val endedAt: LocalDateTime,
    val likeCount: Long,
    val reviewCount: Long,
    val averageRating: Double?,
    val tags: List<TagResponse>,
)
