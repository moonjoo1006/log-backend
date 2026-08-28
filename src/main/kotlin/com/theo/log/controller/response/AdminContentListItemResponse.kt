package com.theo.log.controller.response

import com.theo.log.domain.common.CategoryType
import com.theo.log.domain.common.SchedulePhase
import java.time.LocalDateTime

data class AdminContentListItemResponse(
    val id: Long,
    val categoryType: CategoryType,
    val title: String,
    val coverImageUrl: String?,
    val author: String?,
    val publisher: String?,
    val isbn: String?,
    val director: String?,
    val runtimeMinutes: Int?,
    val createdAt: LocalDateTime,
    // 노출 기간. 스케줄이 없으면 null.
    val startedAt: LocalDateTime?,
    val endedAt: LocalDateTime?,
    val schedulePhase: SchedulePhase,
)
