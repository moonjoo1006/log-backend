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
    val isLiked: Boolean,
    /** 미처리(PENDING) 신고가 하나라도 접수돼 있는지. 반려된 신고는 포함하지 않는다. */
    val isReported: Boolean,
    val quotes: List<ReviewQuoteItemResponse>,
    val questions: List<ReviewQuestionItemResponse>,
    val createdAt: LocalDateTime,
)