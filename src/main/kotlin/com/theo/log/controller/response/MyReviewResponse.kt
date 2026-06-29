package com.theo.log.controller.response

import java.time.LocalDateTime

data class MyReviewResponse(
    val reviewId: Long,
    val contentId: Long,
    val contentTitle: String,
    val contentAuthor: String?,
    val contentCoverImageUrl: String?,
    val shortComment: String?,
    val rating: Byte?,
    val likeCount: Long,
    val commentCount: Long,
    val quotes: List<ReviewQuoteItemResponse>,
    val questions: List<ReviewQuestionItemResponse>,
    val createdAt: LocalDateTime,
)