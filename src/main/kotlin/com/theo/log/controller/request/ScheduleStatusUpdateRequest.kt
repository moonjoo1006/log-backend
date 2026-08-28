package com.theo.log.controller.request

import com.theo.log.domain.common.ScheduleStatus

/** 노출 중단(OFF) / 재개(ON). */
data class ScheduleStatusUpdateRequest(
    val status: ScheduleStatus,
)
