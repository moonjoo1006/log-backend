package com.theo.log.controller.response

import com.theo.log.domain.common.ScheduleStatus
import java.time.LocalDateTime

data class AdminScheduleListItemResponse(
    val scheduleId: Long,
    val contentId: Long,
    val title: String,
    val coverImageUrl: String?,
    val startedAt: LocalDateTime,
    val endedAt: LocalDateTime,
    // OFF(중단)면 기간 겹침 판정에서 빠진다. 달력은 흐리게 보여준다.
    val status: ScheduleStatus,
    val memo: String?,
)
