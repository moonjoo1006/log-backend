package com.theo.log.controller.response

import java.time.LocalDateTime

data class ReviewDetailResponse(
    val reviewId: Long,
    val userId: Long,
    val nickname: String,
    val profileImageUrl: String?,
    val contentId: Long,
    val comment: String?,
    val shortComment: String?,
    val rating: Byte?,
    val isLiked: Boolean,
    val likeCount: Long,
    val commentCount: Long,
    val quotes: List<ReviewQuoteItemResponse>,
    val questions: List<ReviewQuestionItemResponse>,
    val createdAt: LocalDateTime,
)
