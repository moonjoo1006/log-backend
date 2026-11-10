package com.theo.log.controller.request

/** 책의 태그 전체 저장. 보낸 목록으로 통째로 바뀌며, 목록 순서가 노출 순서다. 빈 목록이면 모두 뗀다. */
data class ContentTagsUpdateRequest(
    val tagIds: List<Long> = emptyList(),
)
