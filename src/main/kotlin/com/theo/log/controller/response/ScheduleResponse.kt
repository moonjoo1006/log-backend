package com.theo.log.controller.response

import com.theo.log.domain.common.SchedulePhase
import java.time.LocalDateTime

data class ScheduleResponse(
    val scheduleId: Long,
    val startedAt: LocalDateTime,
    val endedAt: LocalDateTime,
    val memo: String?,
    val schedulePhase: SchedulePhase,
)
