package com.theo.log.application

import com.theo.log.controller.response.SchedulePageResponse
import com.theo.log.controller.response.ScheduledContentResponse
import com.theo.log.domain.jpa.service.ContentLikeService
import com.theo.log.domain.jpa.service.ReviewService
import com.theo.log.domain.jpa.service.ScheduleService
import org.springframework.data.domain.Page
import org.springframework.stereotype.Service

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
}