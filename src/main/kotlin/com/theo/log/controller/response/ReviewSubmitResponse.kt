package com.theo.log.controller.response

import com.theo.log.domain.common.ReviewStatus

data class ReviewSubmitResponse(
    val reviewId: Long,
    val status: ReviewStatus,
)
