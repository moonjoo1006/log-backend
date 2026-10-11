package com.theo.log.controller.request

/** 책의 추천 질문 전체 저장. 보낸 목록으로 통째로 바뀌며, 목록 순서가 노출 순서다. 빈 목록이면 모두 지운다. */
data class ContentQuestionsUpdateRequest(
    val questions: List<String> = emptyList(),
)
