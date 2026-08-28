package com.theo.log.controller.request

import java.time.LocalDateTime

/** 노출 기간 설정. 스케줄이 없으면 새로 만들고, 있으면 기간을 바꾼다. */
data class ScheduleUpdateRequest(
    val startedAt: LocalDateTime,
    val endedAt: LocalDateTime,
    val memo: String? = null,
)
