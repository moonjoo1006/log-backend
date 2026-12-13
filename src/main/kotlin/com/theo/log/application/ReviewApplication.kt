package com.theo.log.application

import com.theo.log.controller.request.ReviewCreateRequest
import com.theo.log.controller.response.BestReviewSelectResponse
import com.theo.log.controller.response.LatestBestReviewResponse
import com.theo.log.controller.response.DraftReviewResponse
import com.theo.log.controller.response.MyReviewResponse
import com.theo.log.controller.response.ReviewDetailResponse
import com.theo.log.controller.response.ReviewListItemResponse
import com.theo.log.controller.response.ContentQuestionResponse
import com.theo.log.controller.response.ReviewQuestionItemResponse
import com.theo.log.controller.response.ReviewQuoteItemResponse
import com.theo.log.controller.response.ReviewLikeResponse
import com.theo.log.controller.response.MyContentReviewResponse
import com.theo.log.controller.response.ReviewSubmitResponse
import com.theo.log.controller.response.ReviewWritePageResponse
import com.theo.log.controller.response.UserReviewResponse
import com.theo.log.domain.common.ReportStatus
import com.theo.log.domain.common.ReportTargetType
import com.theo.log.domain.common.ReviewStatus
import com.theo.log.domain.exception.BusinessException
import com.theo.log.domain.exception.ErrorCode
import com.theo.log.domain.jpa.entity.Review
import com.theo.log.domain.jpa.service.ContentQuestionService
import com.theo.log.domain.jpa.service.ContentService
import com.theo.log.domain.jpa.service.ReviewAnswerService
import com.theo.log.domain.jpa.service.ReviewCommentService
import com.theo.log.domain.jpa.service.ReviewLikeService
import com.theo.log.domain.jpa.service.ReviewQuestionService
import com.theo.log.domain.jpa.service.ReportService
import com.theo.log.domain.jpa.service.ReviewQuoteService
import com.theo.log.domain.jpa.service.ReviewService
import com.theo.log.domain.jpa.service.ScheduleService
import com.theo.log.domain.jpa.service.UserService
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
class ReviewApplication(
    val reviewService: ReviewService,
    val reviewQuoteService: ReviewQuoteService,
    val reviewQuestionService: ReviewQuestionService,
    val contentQuestionService: ContentQuestionService,
    val reviewAnswerService: ReviewAnswerService,
    val scheduleService: ScheduleService,
    val reviewLikeService: ReviewLikeService,
    val reviewCommentService: ReviewCommentService,
    val userService: UserService,
    val contentService: ContentService,
    val reportService: ReportService,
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
        val quotesByReviewId = buildQuotesByReviewId(reviewIds)
        val questionsByReviewId = buildQuestionsByReviewId(reviewIds)
        val likeCountByReviewId = reviewLikeService.countByReviews(reviewIds)
        val commentCountByReviewId = reviewCommentService.countByReviews(reviewIds)
        val likedReviewIds = reviewLikeService.findLikedReviewIds(userId, reviewIds)
        val reportedReviewIds = reportService.findReportedTargetIds(
            ReportTargetType.REVIEW, ReportStatus.PENDING, reviewIds,
        )

        return reviews.map { review ->
            MyReviewResponse(
                reviewId = review.id,
                contentId = review.content.id,
                contentTitle = review.content.title,
                contentAuthor = review.content.author,
                contentCoverImageUrl = review.content.coverImageUrl,
                shortComment = review.shortComment,
                rating = review.rating,
                likeCount = likeCountByReviewId[review.id] ?: 0L,
                commentCount = commentCountByReviewId[review.id] ?: 0L,
                isLiked = review.id in likedReviewIds,
                isReported = review.id in reportedReviewIds,
                quotes = quotesByReviewId[review.id] ?: emptyList(),
                questions = questionsByReviewId[review.id] ?: emptyList(),
                createdAt = review.createdAt,
            )
        }
    }

    fun getUserReviews(viewerId: Long?, targetUserId: Long): List<UserReviewResponse> {
        val reviews = reviewService.findVisiblePublishedByUser(targetUserId)
        val reviewIds = reviews.map { it.id }
        val quotesByReviewId = buildQuotesByReviewId(reviewIds)
        val questionsByReviewId = buildQuestionsByReviewId(reviewIds)
        val likeCountByReviewId = reviewLikeService.countByReviews(reviewIds)
        val commentCountByReviewId = reviewCommentService.countByReviews(reviewIds)
        val likedReviewIds = viewerId?.let { reviewLikeService.findLikedReviewIds(it, reviewIds) } ?: emptySet()

        return reviews.map { review ->
            UserReviewResponse(
                reviewId = review.id,
                contentId = review.content.id,
                contentTitle = review.content.title,
                contentAuthor = review.content.author,
                contentCoverImageUrl = review.content.coverImageUrl,
                shortComment = review.shortComment,
                rating = review.rating,
                likeCount = likeCountByReviewId[review.id] ?: 0L,
                commentCount = commentCountByReviewId[review.id] ?: 0L,
                isLiked = review.id in likedReviewIds,
                quotes = quotesByReviewId[review.id] ?: emptyList(),
                questions = questionsByReviewId[review.id] ?: emptyList(),
                createdAt = review.createdAt,
            )
        }
    }

    private fun buildQuotesByReviewId(reviewIds: List<Long>): Map<Long, List<ReviewQuoteItemResponse>> {
        return reviewQuoteService.findByReviewIds(reviewIds)
            .groupBy { it.reviewId }
            .mapValues { (_, quotes) ->
                quotes.sortedBy { it.id }
                    .map { ReviewQuoteItemResponse(id = it.id, quote = it.quote, reason = it.reason) }
            }
    }

    private fun buildQuestionsByReviewId(reviewIds: List<Long>): Map<Long, List<ReviewQuestionItemResponse>> {
        val answersByQuestionId = reviewAnswerService.findByReviewIds(reviewIds).associateBy { it.reviewQuestionId }
        return reviewQuestionService.findByReviewIds(reviewIds)
            .groupBy { it.reviewId }
            .mapValues { (_, questions) ->
                questions.sortedBy { it.sequence }
                    .map { q ->
                        ReviewQuestionItemResponse(
                            id = q.id,
                            question = q.question,
                            sequence = q.sequence,
                            answer = answersByQuestionId[q.id]?.answer,
                        )
                    }
            }
    }

    fun getReviews(userId: Long?, contentId: Long, page: Int, size: Int): Page<ReviewListItemResponse> {
        val reviewPage = reviewService.findByContent(contentId, page, size)
        return PageImpl(toListItems(userId, reviewPage.content), reviewPage.pageable, reviewPage.totalElements)
    }

    /** 콘텐츠의 베스트 리뷰. 동점 선정이면 여러 개, 아직 선정 전이면 빈 목록. */
    @Transactional(readOnly = true)
    fun getBestReviews(userId: Long?, contentId: Long): List<ReviewListItemResponse> {
        return toListItems(userId, reviewService.findVisibleBestByContent(contentId))
    }

    /** 전체 공지 팝업용. 가장 최근에 끝난 회차의 베스트 리뷰. 보여줄 베스트가 없으면 null. */
    @Transactional(readOnly = true)
    fun getLatestBestReviews(userId: Long?): LatestBestReviewResponse? {
        val content = scheduleService.findLatestWithBestReview()?.content ?: return null
        val reviews = getBestReviews(userId, content.id)
        if (reviews.isEmpty()) return null

        return LatestBestReviewResponse(
            contentId = content.id,
            title = content.title,
            author = content.author,
            coverImageUrl = content.coverImageUrl,
            reviews = reviews,
        )
    }

    /**
     * 노출 기간이 끝난 콘텐츠의 베스트 리뷰를 (재)선정한다. 기간 안에 작성된 리뷰 중 기간 안에 받은 좋아요가 가장 많은 리뷰이며,
     * 동점이면 모두 베스트다. 누를 때마다 기존 베스트를 지우고 다시 계산한다.
     */
    @Transactional
    fun selectBestReviews(contentId: Long): BestReviewSelectResponse {
        val schedule = scheduleService.findByContentId(contentId)
            ?: throw BusinessException(ErrorCode.SCHEDULE_NOT_FOUND)
        if (!schedule.endedAt.isBefore(LocalDateTime.now())) {
            throw BusinessException(ErrorCode.SCHEDULE_NOT_ENDED)
        }

        val likeCountByReviewId = reviewService.countLikesInPeriod(contentId, schedule.startedAt, schedule.endedAt)
        val maxLikeCount = likeCountByReviewId.values.maxOrNull() ?: 0L
        val bestReviewIds = likeCountByReviewId.filterValues { it == maxLikeCount }.keys.sorted()

        reviewService.replaceBest(contentId, bestReviewIds)
        return BestReviewSelectResponse(reviewIds = bestReviewIds, likeCount = maxLikeCount)
    }

    private fun toListItems(userId: Long?, reviews: List<Review>): List<ReviewListItemResponse> {
        val reviewIds = reviews.map { it.id }

        val quotesByReviewId = reviewQuoteService.findByReviewIds(reviewIds).groupBy { it.reviewId }
        val questionsByReviewId = reviewQuestionService.findByReviewIds(reviewIds).groupBy { it.reviewId }
        val answersByQuestionId = reviewAnswerService.findByReviewIds(reviewIds).associateBy { it.reviewQuestionId }
        val likeCountByReviewId = reviewLikeService.countByReviews(reviewIds)
        val commentCountByReviewId = reviewCommentService.countByReviews(reviewIds)
        val likedReviewIds = userId?.let { reviewLikeService.findLikedReviewIds(it, reviewIds) } ?: emptySet()

        return reviews.map { review ->
            val quotes = (quotesByReviewId[review.id] ?: emptyList())
                .sortedBy { it.id }
                .map { ReviewQuoteItemResponse(id = it.id, quote = it.quote, reason = it.reason) }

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
                isLiked = review.id in likedReviewIds,
                isBest = review.best,
                isMine = userId != null && review.user.id == userId,
                likeCount = likeCountByReviewId[review.id] ?: 0L,
                commentCount = commentCountByReviewId[review.id] ?: 0L,
                quotes = quotes,
                questions = questions,
                createdAt = review.createdAt,
            )
        }
    }

    @Transactional(readOnly = true)
    fun getReview(userId: Long?, reviewId: Long): ReviewDetailResponse {
        val review = reviewService.getById(reviewId)
        if (!isViewable(review, userId)) {
            throw NoSuchElementException("존재하지 않는 리뷰입니다.")
        }

        val quotes = reviewQuoteService.findByReviewId(review.id)
            .map { ReviewQuoteItemResponse(id = it.id, quote = it.quote, reason = it.reason) }

        val questions = reviewQuestionService.findByReviewId(review.id)
        val answersByQuestionId = reviewAnswerService.findByReviewId(review.id)
            .associateBy { it.reviewQuestionId }

        return ReviewDetailResponse(
            reviewId = review.id,
            userId = review.user.id,
            nickname = review.user.nickname,
            profileImageUrl = review.user.profileImageUrl,
            contentId = review.content.id,
            comment = review.comment,
            shortComment = review.shortComment,
            rating = review.rating,
            isLiked = userId?.let { reviewLikeService.isLiked(it, review.id) } ?: false,
            likeCount = reviewLikeService.countByReview(review.id),
            commentCount = reviewCommentService.countByReview(review.id),
            quotes = quotes,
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

    /** 발행된 리뷰는 누구나, 임시저장 리뷰는 작성자 본인만 조회할 수 있다. */
    private fun isViewable(review: Review, userId: Long?): Boolean {
        return when (review.status) {
            ReviewStatus.PUBLISHED -> true
            ReviewStatus.DRAFT -> review.user.id == userId
            // 신고 승인으로 가려진 리뷰는 작성자에게도 보이지 않는다
            ReviewStatus.DELETED, ReviewStatus.BLOCKED -> false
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
            .map { ReviewQuoteItemResponse(id = it.id, quote = it.quote, reason = it.reason) }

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
            quotes = quotes,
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
                .map { ReviewQuoteItemResponse(id = it.id, quote = it.quote, reason = it.reason) }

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
            recommendedQuestions = contentQuestionService.findByContentId(contentId).map {
                ContentQuestionResponse(id = it.id, question = it.question, sequence = it.sequence)
            },
            draftData = draftData,
        )
    }

    /** 임시저장: 필수값 검증 없이 DRAFT 상태로 저장. 없으면 생성, 있으면 덮어씀. */
    @Transactional
    fun saveDraft(userId: Long, contentId: Long, request: ReviewCreateRequest): ReviewSubmitResponse {
        val review = findOrCreateReview(userId, contentId)
        applyReview(review, request, ReviewStatus.DRAFT)
        return ReviewSubmitResponse(reviewId = review.id, status = review.status)
    }

    /** 발행 및 수정: 한줄평·별점 필수. PUBLISHED 상태로 저장. 없으면 생성, 있으면 덮어씀. */
    @Transactional
    fun publishReview(userId: Long, contentId: Long, request: ReviewCreateRequest): ReviewSubmitResponse {
        requireNotNull(request.shortComment) { "작성 완료 시 한줄평은 필수입니다." }
        requireNotNull(request.rating) { "작성 완료 시 별점은 필수입니다." }

        val review = findOrCreateReview(userId, contentId)
        applyReview(review, request, ReviewStatus.PUBLISHED)
        return ReviewSubmitResponse(reviewId = review.id, status = review.status)
    }

    private fun findOrCreateReview(userId: Long, contentId: Long): Review {
        reviewService.findActiveReview(userId, contentId)?.let { return it }
        val user = userService.getById(userId)
        val content = contentService.getById(contentId)
        return reviewService.create(Review(user = user, content = content, status = ReviewStatus.DRAFT))
    }

    private fun applyReview(review: Review, request: ReviewCreateRequest, status: ReviewStatus) {
        review.update(
            shortComment = request.shortComment,
            rating = request.rating,
            comment = request.comment,
            status = status,
        )

        reviewQuoteService.replaceForReview(
            review.id,
            request.quotes.map { ReviewQuoteService.QuoteItem(quote = it.quote, reason = it.reason) },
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
    }

    @Transactional
    fun deleteReview(userId: Long, reviewId: Long) {
        val review = reviewService.getById(reviewId)
        if (review.user.id != userId) {
            throw BusinessException(ErrorCode.REVIEW_ACCESS_DENIED)
        }
        deleteWithChildren(review)
    }

    /** 탈퇴 정리용. 그 유저의 리뷰를 상태와 무관하게 전부, 딸린 데이터와 함께 지운다. */
    @Transactional
    fun deleteAllByUser(userId: Long) {
        reviewService.findAllByUser(userId).forEach { deleteWithChildren(it) }
    }

    private fun deleteWithChildren(review: Review) {
        // 댓글에 달린 신고는 reviewCommentService.deleteByReview가 함께 지운다
        reviewCommentService.deleteByReview(review.id)
        reviewLikeService.deleteByReview(review.id)
        reviewAnswerService.deleteByReview(review.id)
        reviewQuestionService.deleteByReview(review.id)
        reviewQuoteService.deleteByReview(review.id)
        reportService.deleteByTarget(ReportTargetType.REVIEW, review.id)
        reviewService.delete(review)
    }
}
