package com.theo.log.application

import com.theo.log.controller.response.ContentDetailResponse
import com.theo.log.controller.response.ContentLikeResponse
import com.theo.log.controller.response.ContentListItemResponse
import com.theo.log.controller.response.ContentReviewStatusResponse
import com.theo.log.controller.response.ContentStatsResponse
import com.theo.log.domain.common.CategoryType
import com.theo.log.domain.jpa.service.ContentLikeService
import com.theo.log.domain.jpa.service.ContentService
import com.theo.log.domain.jpa.service.ReviewService
import org.springframework.data.domain.Page
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ContentApplication(
    val contentService: ContentService,
    val reviewService: ReviewService,
    val contentLikeService: ContentLikeService,
) {

    @Transactional(readOnly = true)
    fun getContents(category: CategoryType?, keyword: String?, page: Int, size: Int): Page<ContentListItemResponse> {
        return contentService.findContents(category, keyword, page, size).map { content ->
            ContentListItemResponse(
                id = content.id,
                categoryType = content.categoryType,
                title = content.title,
                coverImageUrl = content.coverImageUrl,
                author = content.author,
                publisher = content.publisher,
                isbn = content.isbn,
                director = content.director,
                runtimeMinutes = content.runtimeMinutes,
                createdAt = content.createdAt,
            )
        }
    }

    @Transactional(readOnly = true)
    fun getDetail(userId: Long, contentId: Long): ContentDetailResponse {
        val content = contentService.getById(contentId)
        return ContentDetailResponse(
            id = content.id,
            categoryType = content.categoryType,
            title = content.title,
            description = content.description,
            coverImageUrl = content.coverImageUrl,
            author = content.author,
            publisher = content.publisher,
            isbn = content.isbn,
            director = content.director,
            runtimeMinutes = content.runtimeMinutes,
            liked = contentLikeService.isLiked(userId, contentId),
            reviewCount = reviewService.countByContent(contentId),
            likeCount = contentLikeService.countByContent(contentId),
            averageRating = reviewService.averageRatingByContent(contentId),
        )
    }

    fun getStats(contentId: Long): ContentStatsResponse {
        return ContentStatsResponse(
            reviewCount = reviewService.countByContent(contentId),
            likeCount = contentLikeService.countByContent(contentId),
            averageRating = reviewService.averageRatingByContent(contentId),
        )
    }

    fun toggleLike(userId: Long, contentId: Long): ContentLikeResponse {
        contentLikeService.toggle(userId, contentId)
        return ContentLikeResponse(
            liked = contentLikeService.isLiked(userId, contentId),
            likeCount = contentLikeService.countByContent(contentId),
        )
    }

    fun getLikeStatus(userId: Long, contentId: Long): ContentLikeResponse {
        return ContentLikeResponse(
            liked = contentLikeService.isLiked(userId, contentId),
            likeCount = contentLikeService.countByContent(contentId),
        )
    }

    fun getReviewStatus(userId: Long, contentId: Long): ContentReviewStatusResponse {
        val review = reviewService.findActiveReview(userId, contentId)
        return ContentReviewStatusResponse(
            exists = review != null,
            reviewId = review?.id,
            status = review?.status,
        )
    }
}