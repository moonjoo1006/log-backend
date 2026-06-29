package com.theo.log.controller.response

import java.time.LocalDateTime

data class ReviewWritePageResponse(
    val content: ContentInfo,
    val deadlineAt: LocalDateTime?,
    val draftData: DraftData?,
) {
    data class ContentInfo(
        val id: Long,
        val title: String,
        val author: String?,
        val coverImageUrl: String?,
        val description: String?,
    )

    data class DraftData(
        val reviewId: Long,
        val shortComment: String?,
        val rating: Byte?,
        val comment: String?,
        val quotes: List<ReviewQuoteItemResponse>,
        val answers: List<AnswerWithQuestionResponse>,
    )

    data class AnswerWithQuestionResponse(
        val question: String,
        val answer: String,
        val sequence: Int,
    )
}
