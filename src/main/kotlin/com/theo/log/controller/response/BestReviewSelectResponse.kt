package com.theo.log.controller.response

data class BestReviewSelectResponse(
    // 베스트로 선정된 리뷰. 동점이면 여러 개, 기간 내 좋아요가 하나도 없으면 비어 있다.
    val reviewIds: List<Long>,
    // 선정 기준이 된 기간 내 좋아요 수. 선정된 리뷰가 없으면 0.
    val likeCount: Long,
)
