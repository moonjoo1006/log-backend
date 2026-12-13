package com.theo.log.controller.response

/** 베스트 리뷰 공지 팝업. 프론트는 contentId 를 저장해 두고 바뀌었을 때만 팝업을 띄운다. */
data class LatestBestReviewResponse(
    val contentId: Long,
    val title: String,
    val author: String?,
    val coverImageUrl: String?,
    // 동점이면 여러 개. 각 리뷰의 isMine 으로 내가 쓴 리뷰인지 구분한다.
    val reviews: List<ReviewListItemResponse>,
)
