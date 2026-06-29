package com.theo.log.controller.response

import com.theo.log.domain.common.ReviewStatus
import java.time.LocalDateTime

data class MyContentReviewResponse(
    val reviewId: Long,
    val contentId: Long,
    val status: ReviewStatus,
    val shortComment: String?,
    val comment: String?,
    val rating: Byte?,
    val quotes: List<ReviewQuoteItemResponse>,
    val questions: List<ReviewQuestionItemResponse>,
    val createdAt: LocalDateTime,
)
