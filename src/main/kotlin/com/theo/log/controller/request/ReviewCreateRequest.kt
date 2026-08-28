package com.theo.log.controller.request

import jakarta.validation.constraints.Max
import jakarta.validation.constraints.Min

data class ReviewCreateRequest(
    val shortComment: String?,                                     // 한줄평
    @field:Min(1) @field:Max(5)
    val rating: Byte?,                                             // 별점 (1~5)
    val comment: String? = null,                                  // 자유독후감
    val quotes: List<QuoteItem> = emptyList(),                    // 감명깊은 문장
    val questionAnswers: List<QuestionAnswerItem> = emptyList(),  // 질의응답
) {
    data class QuoteItem(val quote: String, val reason: String?)  // 문장 + 왜 감명깊었는지
    data class QuestionAnswerItem(val question: String, val answer: String)
}
