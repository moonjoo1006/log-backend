package com.theo.log.application

import com.theo.log.controller.request.ReviewCreateRequest
import com.theo.log.controller.response.DraftReviewResponse
import com.theo.log.controller.response.MyReviewResponse
import com.theo.log.controller.response.ReviewListItemResponse
import com.theo.log.controller.response.ReviewQuestionItemResponse
import com.theo.log.controller.response.ReviewQuoteItemResponse
import com.theo.log.controller.response.ReviewLikeResponse
import com.theo.log.controller.response.MyContentReviewResponse
import com.theo.log.controller.response.ReviewSubmitResponse
import com.theo.log.controller.response.ReviewWritePageResponse
import com.theo.log.domain.common.ReviewStatus
import com.theo.log.domain.jpa.entity.Review
import com.theo.log.domain.jpa.service.ContentService
import com.theo.log.domain.jpa.service.ReviewAnswerService
import com.theo.log.domain.jpa.service.ReviewCommentService
import com.theo.log.domain.jpa.service.ReviewLikeService
import com.theo.log.domain.jpa.service.ReviewQuestionService
import com.theo.log.domain.jpa.service.ReviewQuoteService
import com.theo.log.domain.jpa.service.ReviewService
import com.theo.log.domain.jpa.service.ScheduleService
import com.theo.log.domain.jpa.service.UserService
import org.springframework.data.domain.Page
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ReviewApplication(
    val reviewService: ReviewService,
    val reviewQuoteService: ReviewQuoteService,
    val reviewQuestionService: ReviewQuestionService,
    val reviewAnswerService: ReviewAnswerService,
    val scheduleService: ScheduleService,
    val reviewLikeService: ReviewLikeService,
    val reviewCommentService: ReviewCommentService,
    val userService: UserService,
    val contentService: ContentService,
) {

    fun getDraftReviews(userId: Long): List<DraftReviewResponse> {
        val drafts = reviewService.findDraftsByUser(userId)
        val deadlineByContentId = scheduleService.findCurrentSchedules()
            .associate { it.content.id to it.endedAt }

        return drafts.map { review ->
            DraftReviewResponse(
                reviewId = review.id,
                contentId = review.content.id,
                title = review.content.title,
                author = review.content.author,
                coverImageUrl = review.content.coverImageUrl,
                savedAt = review.updatedAt,
                reviewDeadline = deadlineByContentId[review.content.id],
            )
        }
    }

    fun getMyReviews(userId: Long): List<MyReviewResponse> {
        val reviews = reviewService.findPublishedByUser(userId)
        val reviewIds = reviews.map { it.id }

        val quotesByReviewId = reviewQuoteService.findByReviewIds(reviewIds).groupBy { it.reviewId }
        val questionsByReviewId = reviewQuestionService.findByReviewIds(reviewIds).groupBy { it.reviewId }
        val answersByQuestionId = reviewAnswerService.findByReviewIds(reviewIds).associateBy { it.reviewQuestionId }

        return reviews.map { review ->
            val quotes = (quotesByReviewId[review.id] ?: emptyList())
                .sortedBy { it.sequence }
                .map { ReviewQuoteItemResponse(id = it.id, quote = it.quote, sequence = it.sequence) }

            val questions = (questionsByReviewId[review.id] ?: emptyList())
                .sortedBy { it.sequence }
                .map { q ->
                    ReviewQuestionItemResponse(
                        id = q.id,
                        question = q.question,
                        sequence = q.sequence,
                        answer = answersByQuestionId[q.id]?.answer,
                    )
                }

            MyReviewResponse(
                reviewId = review.id,
                contentId = review.content.id,
                contentTitle = review.content.title,
                contentAuthor = review.content.author,
                contentCoverImageUrl = review.content.coverImageUrl,
                shortComment = review.shortComment,
                rating = review.rating,
                likeCount = reviewLikeService.countByReview(review.id),
                commentCount = reviewCommentService.countByReview(review.id),
                quotes = quotes,
                questions = questions,
                createdAt = review.createdAt,
            )
        }
    }

    fun getReviews(userId: Long?, contentId: Long, page: Int, size: Int): Page<ReviewListItemResponse> {
        val reviewPage = reviewService.findByContent(contentId, page, size)
        val reviewIds = reviewPage.content.map { it.id }

        val quotesByReviewId = reviewQuoteService.findByReviewIds(reviewIds).groupBy { it.reviewId }
        val questionsByReviewId = reviewQuestionService.findByReviewIds(reviewIds).groupBy { it.reviewId }
        val answersByQuestionId = reviewAnswerService.findByReviewIds(reviewIds).associateBy { it.reviewQuestionId }

        return reviewPage.map { review ->
            val quotes = (quotesByReviewId[review.id] ?: emptyList())
                .sortedBy { it.sequence }
                .map { ReviewQuoteItemResponse(id = it.id, quote = it.quote, sequence = it.sequence) }

            val questions = (questionsByReviewId[review.id] ?: emptyList())
                .sortedBy { it.sequence }
                .map { q ->
                    ReviewQuestionItemResponse(
                        id = q.id,
                        question = q.question,
                        sequence = q.sequence,
                        answer = answersByQuestionId[q.id]?.answer,
                    )
                }

            ReviewListItemResponse(
                reviewId = review.id,
                userId = review.user.id,
                nickname = review.user.nickname,
                profileImageUrl = review.user.profileImageUrl,
                comment = review.comment,
                shortComment = review.shortComment,
                rating = review.rating,
                isLiked = userId?.let { reviewLikeService.isLiked(it, review.id) } ?: false,
                likeCount = reviewLikeService.countByReview(review.id),
                commentCount = reviewCommentService.countByReview(review.id),
                quotes = quotes,
                questions = questions,
                createdAt = review.createdAt,
            )
        }
    }

    fun toggleLike(userId: Long, reviewId: Long): ReviewLikeResponse {
        reviewLikeService.toggle(userId, reviewId)
        return ReviewLikeResponse(
            liked = reviewLikeService.isLiked(userId, reviewId),
            likeCount = reviewLikeService.countByReview(reviewId),
        )
    }

    @Transactional(readOnly = true)
    fun getMyReviewByContent(userId: Long, contentId: Long): MyContentReviewResponse? {
        val review = reviewService.findActiveReview(userId, contentId) ?: return null

        val quotes = reviewQuoteService.findByReviewId(review.id)
            .map { ReviewQuoteItemResponse(id = it.id, quote = it.quote, sequence = it.sequence) }

        val questions = reviewQuestionService.findByReviewId(review.id)
        val answersByQuestionId = reviewAnswerService.findByReviewId(review.id)
            .associateBy { it.reviewQuestionId }

        return MyContentReviewResponse(
            reviewId = review.id,
            contentId = review.content.id,
            status = review.status,
            shortComment = review.shortComment,
            comment = review.comment,
            rating = review.rating,
            quotes = quotes.sortedBy { it.sequence },
            questions = questions.sortedBy { it.sequence }.map { q ->
                ReviewQuestionItemResponse(
                    id = q.id,
                    question = q.question,
                    sequence = q.sequence,
                    answer = answersByQuestionId[q.id]?.answer,
                )
            },
            createdAt = review.createdAt,
        )
    }

    @Transactional(readOnly = true)
    fun getWritePage(userId: Long, contentId: Long): ReviewWritePageResponse {
        val content = contentService.getById(contentId)
        val schedule = scheduleService.findCurrentScheduleByContentId(contentId)
        val existingReview = reviewService.findActiveReview(userId, contentId)

        val draftData = existingReview?.let { review ->
            val quotes = reviewQuoteService.findByReviewId(review.id)
                .map { ReviewQuoteItemResponse(id = it.id, quote = it.quote, sequence = it.sequence) }

            val questions = reviewQuestionService.findByReviewId(review.id)
            val answersByQuestionId = reviewAnswerService.findByReviewId(review.id)
                .associateBy { it.reviewQuestionId }

            val answers = questions.map { q ->
                ReviewWritePageResponse.AnswerWithQuestionResponse(
                    question = q.question,
                    answer = answersByQuestionId[q.id]?.answer ?: "",
                    sequence = q.sequence,
                )
            }

            ReviewWritePageResponse.DraftData(
                reviewId = review.id,
                shortComment = review.shortComment,
                rating = review.rating,
                comment = review.comment,
                quotes = quotes,
                answers = answers,
            )
        }

        return ReviewWritePageResponse(
            content = ReviewWritePageResponse.ContentInfo(
                id = content.id,
                title = content.title,
                author = content.author,
                coverImageUrl = content.coverImageUrl,
                description = content.description,
            ),
            deadlineAt = schedule?.endedAt,
            draftData = draftData,
        )
    }

    @Transactional
    fun saveReview(userId: Long, contentId: Long, request: ReviewCreateRequest, asDraft: Boolean): ReviewSubmitResponse {
        val existingReview = reviewService.findActiveReview(userId, contentId)

        if (!asDraft) {
            requireNotNull(request.shortComment) { "작성 완료 시 한줄평은 필수입니다." }
            requireNotNull(request.rating) { "작성 완료 시 별점은 필수입니다." }
        }

        val targetStatus = if (asDraft) ReviewStatus.DRAFT else ReviewStatus.PUBLISHED
        val user = userService.getById(userId)
        val content = contentService.getById(contentId)

        val review = existingReview ?: reviewService.create(
            Review(user = user, content = content, status = ReviewStatus.DRAFT)
        )

        review.update(
            shortComment = request.shortComment,
            rating = request.rating,
            comment = request.comment,
            status = targetStatus,
        )

        reviewQuoteService.replaceForReview(
            review.id,
            request.quotes.map { ReviewQuoteService.QuoteItem(quote = it.quote, sequence = it.sequence) },
        )

        val sequenceToQuestionId = reviewQuestionService.replaceForReview(
            review.id,
            request.questionAnswers.map { ReviewQuestionService.QuestionAnswerItem(question = it.question, answer = it.answer) },
        )
        reviewAnswerService.replaceForReview(
            review.id,
            sequenceToQuestionId,
            request.questionAnswers.map { ReviewAnswerService.AnswerItem(answer = it.answer) },
        )

        return ReviewSubmitResponse(reviewId = review.id, status = review.status)
    }
}
