package com.theo.log.controller.response

import java.time.LocalDateTime

data class DraftReviewResponse(
    val reviewId: Long,
    val contentId: Long,
    val title: String,
    val author: String?,
    val coverImageUrl: String?,
    val savedAt: LocalDateTime,
    val reviewDeadline: LocalDateTime?,
)