package com.theo.log.controller.response

import com.theo.log.domain.common.CategoryType
import com.theo.log.domain.common.SchedulePhase
import java.time.LocalDateTime

data class AdminContentDetailResponse(
    val id: Long,
    val categoryType: CategoryType,
    val title: String,
    val description: String?,
    val coverImageUrl: String?,
    val purchaseUrl: String?,
    val author: String?,
    val publisher: String?,
    val isbn: String?,
    val director: String?,
    val runtimeMinutes: Int?,
    val createdAt: LocalDateTime,
    // 노출 스케줄. 미예약이면 모두 null 이고 schedulePhase 는 NONE.
    val startedAt: LocalDateTime?,
    val endedAt: LocalDateTime?,
    val memo: String?,
    val schedulePhase: SchedulePhase,
    // 통계
    val reviewCount: Long,
    val likeCount: Long,
    val averageRating: Double?,
)
