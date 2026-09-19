package com.theo.log.application

import com.theo.log.controller.response.AdminScheduleListItemResponse
import com.theo.log.controller.response.SchedulePageResponse
import com.theo.log.controller.response.ScheduledContentResponse
import com.theo.log.domain.jpa.service.ContentLikeService
import com.theo.log.domain.jpa.service.ReviewService
import com.theo.log.domain.jpa.service.ScheduleService
import org.springframework.data.domain.Page
import org.springframework.stereotype.Service
import java.time.LocalDate

@Service
class ScheduleApplication(
    val scheduleService: ScheduleService,
    val reviewService: ReviewService,
    val contentLikeService: ContentLikeService,
) {

    fun getCurrentSchedules(): List<ScheduledContentResponse> {
        return scheduleService.findCurrentSchedules().map { schedule ->
            ScheduledContentResponse(
                scheduleId = schedule.id,
                contentId = schedule.content.id,
                categoryType = schedule.content.categoryType,
                title = schedule.content.title,
                description = schedule.content.description,
                author = schedule.content.author,
                coverImageUrl = schedule.content.coverImageUrl,
                purchaseUrl = schedule.content.purchaseUrl,
                startedAt = schedule.startedAt,
                endedAt = schedule.endedAt,
                memo = schedule.memo,
            )
        }
    }

    fun getSchedules(page: Int, size: Int): Page<SchedulePageResponse> {
        return scheduleService.findSchedules(page, size).map { schedule ->
            val contentId = schedule.content.id
            SchedulePageResponse(
                scheduleId = schedule.id,
                contentId = contentId,
                title = schedule.content.title,
                author = schedule.content.author,
                description = schedule.content.description,
                coverImageUrl = schedule.content.coverImageUrl,
                purchaseUrl = schedule.content.purchaseUrl,
                startedAt = schedule.startedAt,
                endedAt = schedule.endedAt,
                likeCount = contentLikeService.countByContent(contentId),
                reviewCount = reviewService.countVisibleByContent(contentId),
                averageRating = reviewService.averageRatingByContent(contentId),
            )
        }
    }

    /**
     * 어드민 달력. from ~ to 와 하루라도 겹치는 스케줄(중단 포함).
     * 스케줄 시각 컨벤션(시작일 00:00:00 ~ 종료일 23:59:59)에 맞춰 날짜를 하루의 시작/끝으로 넓혀 조회한다.
     */
    fun getAdminSchedules(from: LocalDate, to: LocalDate): List<AdminScheduleListItemResponse> {
        return scheduleService.findOverlapping(from.atStartOfDay(), to.atTime(23, 59, 59)).map { schedule ->
            AdminScheduleListItemResponse(
                scheduleId = schedule.id,
                contentId = schedule.content.id,
                title = schedule.content.title,
                coverImageUrl = schedule.content.coverImageUrl,
                startedAt = schedule.startedAt,
                endedAt = schedule.endedAt,
                status = schedule.status,
                memo = schedule.memo,
            )
        }
    }
}