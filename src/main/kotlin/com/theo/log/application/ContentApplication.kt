package com.theo.log.application

import com.theo.log.controller.request.ContentCreateRequest
import com.theo.log.controller.request.ContentQuestionsUpdateRequest
import com.theo.log.controller.request.ContentTagsUpdateRequest
import com.theo.log.controller.request.PurchaseUrlUpdateRequest
import com.theo.log.controller.request.ScheduleStatusUpdateRequest
import com.theo.log.controller.request.ScheduleUpdateRequest
import com.theo.log.controller.response.AdminContentDetailResponse
import com.theo.log.controller.response.AdminContentListItemResponse
import com.theo.log.controller.response.ContentCreateResponse
import com.theo.log.controller.response.ContentDetailResponse
import com.theo.log.controller.response.ContentLikeResponse
import com.theo.log.controller.response.ContentLikesResponse
import com.theo.log.controller.response.ContentListItemResponse
import com.theo.log.controller.response.ContentQuestionResponse
import com.theo.log.controller.response.ContentReviewStatusResponse
import com.theo.log.controller.response.ContentStatsResponse
import com.theo.log.controller.response.ScheduleResponse
import com.theo.log.controller.response.TagResponse
import com.theo.log.domain.common.CategoryType
import com.theo.log.domain.common.SchedulePhase
import com.theo.log.domain.common.ScheduleStatus
import com.theo.log.domain.exception.BusinessException
import com.theo.log.domain.exception.ErrorCode
import com.theo.log.domain.jpa.entity.Content
import com.theo.log.domain.jpa.entity.ContentQuestion
import com.theo.log.domain.jpa.entity.Schedule
import com.theo.log.domain.jpa.entity.Tag
import com.theo.log.domain.jpa.service.ContentLikeService
import com.theo.log.domain.jpa.service.ContentQuestionService
import com.theo.log.domain.jpa.service.ContentService
import com.theo.log.domain.jpa.service.ContentTagService
import com.theo.log.domain.jpa.service.ReviewService
import com.theo.log.domain.jpa.service.ScheduleService
import com.theo.log.domain.jpa.service.TagService
import org.springframework.data.domain.Page
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
class ContentApplication(
    val contentService: ContentService,
    val reviewService: ReviewService,
    val contentLikeService: ContentLikeService,
    val scheduleService: ScheduleService,
    val contentQuestionService: ContentQuestionService,
    val contentTagService: ContentTagService,
    val tagService: TagService,
) {

    @Transactional(readOnly = true)
    fun getContents(category: CategoryType?, keyword: String?, page: Int, size: Int): Page<ContentListItemResponse> {
        val contents = contentService.findContents(category, keyword, page, size)
        val tagsByContent = contentTagService.findTagsByContentIds(contents.content.map { it.id })
        return contents.map { content ->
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
                tags = tagsByContent[content.id].orEmpty().map { it.toTagResponse() },
            )
        }
    }

    /** 어드민 콘텐츠 목록. 노출 기간과 진행 상태를 함께 내려주고, 진행중 → 예정 → 종료 → 미예약 순으로 정렬한다. */
    @Transactional(readOnly = true)
    fun getAdminContents(
        category: CategoryType?,
        keyword: String?,
        phase: SchedulePhase?,
        page: Int,
        size: Int,
    ): Page<AdminContentListItemResponse> {
        // 정렬·탭 필터와 표시가 어긋나지 않도록 쿼리와 상태 계산에 같은 시각을 쓴다.
        val now = LocalDateTime.now()
        return contentService.findAdminContents(category, keyword, phase, now, page, size).map { row ->
            val content = row[0] as Content
            val schedule = row[1] as Schedule?
            AdminContentListItemResponse(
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
                startedAt = schedule?.startedAt,
                endedAt = schedule?.endedAt,
                schedulePhase = phaseOf(schedule, now),
            )
        }
    }

    /** 판정 순서는 ContentRepository.findAdminContents 의 ORDER BY CASE 와 같아야 한다. */
    private fun phaseOf(schedule: Schedule?, now: LocalDateTime): SchedulePhase = when {
        schedule == null -> SchedulePhase.NONE
        schedule.status == ScheduleStatus.OFF -> SchedulePhase.SUSPENDED
        schedule.startedAt.isAfter(now) -> SchedulePhase.UPCOMING
        schedule.endedAt.isBefore(now) -> SchedulePhase.ENDED
        else -> SchedulePhase.ONGOING
    }

    /** 어드민 콘텐츠 상세. 노출 스케줄과 통계를 함께 반환한다. */
    @Transactional(readOnly = true)
    fun getAdminDetail(contentId: Long): AdminContentDetailResponse {
        val content = contentService.getById(contentId)
        val schedule = scheduleService.findByContentId(contentId)
        return AdminContentDetailResponse(
            id = content.id,
            categoryType = content.categoryType,
            title = content.title,
            description = content.description,
            coverImageUrl = content.coverImageUrl,
            purchaseUrl = content.purchaseUrl,
            author = content.author,
            publisher = content.publisher,
            isbn = content.isbn,
            director = content.director,
            runtimeMinutes = content.runtimeMinutes,
            createdAt = content.createdAt,
            startedAt = schedule?.startedAt,
            endedAt = schedule?.endedAt,
            memo = schedule?.memo,
            schedulePhase = phaseOf(schedule, LocalDateTime.now()),
            reviewCount = reviewService.countByContent(contentId),
            likeCount = contentLikeService.countByContent(contentId),
            averageRating = reviewService.averageRatingByContent(contentId),
        )
    }

    /** 노출 기간 설정. 스케줄이 없으면 새로 만든다. 다른 노출중 스케줄과 겹치면 409. */
    @Transactional
    fun updateSchedule(contentId: Long, request: ScheduleUpdateRequest): ScheduleResponse {
        if (!request.startedAt.isBefore(request.endedAt)) {
            throw BusinessException(ErrorCode.INVALID_SCHEDULE_PERIOD)
        }
        val content = contentService.getById(contentId)
        val existing = scheduleService.findByContentId(contentId)

        // 중단된 스케줄의 기간을 바꿀 때도 검사한다. 재개 시점에 겹쳐 있으면 되살릴 수 없기 때문.
        if (scheduleService.existsOverlapped(request.startedAt, request.endedAt, existing?.id)) {
            throw BusinessException(ErrorCode.SCHEDULE_OVERLAPPED)
        }

        val schedule = existing?.also { it.updatePeriod(request.startedAt, request.endedAt, request.memo) }
            ?: scheduleService.create(
                Schedule(
                    content = content,
                    startedAt = request.startedAt,
                    endedAt = request.endedAt,
                    memo = request.memo,
                )
            )
        return scheduleResponseOf(schedule)
    }

    /** 노출 중단(OFF) / 재개(ON). 재개할 때는 중단된 사이에 다른 책이 그 기간을 가져갔을 수 있어 다시 검사한다. */
    @Transactional
    fun updateScheduleStatus(contentId: Long, request: ScheduleStatusUpdateRequest): ScheduleResponse {
        val schedule = scheduleService.findByContentId(contentId)
            ?: throw BusinessException(ErrorCode.SCHEDULE_NOT_FOUND)

        if (request.status == ScheduleStatus.ON &&
            scheduleService.existsOverlapped(schedule.startedAt, schedule.endedAt, schedule.id)
        ) {
            throw BusinessException(ErrorCode.SCHEDULE_OVERLAPPED)
        }

        schedule.changeStatus(request.status)
        return scheduleResponseOf(schedule)
    }

    /** 구매 링크 수정. null 을 보내면 링크를 지운다. */
    @Transactional
    fun updatePurchaseUrl(contentId: Long, request: PurchaseUrlUpdateRequest) {
        contentService.getById(contentId).changePurchaseUrl(request.purchaseUrl)
    }

    /** 어드민: 책의 추천 질문 목록. 없는 콘텐츠면 404. */
    @Transactional(readOnly = true)
    fun getQuestions(contentId: Long): List<ContentQuestionResponse> {
        contentService.getById(contentId)
        return contentQuestionService.findByContentId(contentId).map { it.toResponse() }
    }

    /** 어드민: 책의 추천 질문을 보낸 목록으로 통째로 바꾼다. 앞뒤 공백은 지우고, 빈 문장이나 128자 초과면 400. */
    @Transactional
    fun replaceQuestions(contentId: Long, request: ContentQuestionsUpdateRequest): List<ContentQuestionResponse> {
        contentService.getById(contentId)
        val questions = request.questions.map { it.trim() }
        if (questions.any { it.isEmpty() || it.length > QUESTION_MAX_LENGTH }) {
            throw BusinessException(ErrorCode.INVALID_CONTENT_QUESTION)
        }
        return contentQuestionService.replaceForContent(contentId, questions).map { it.toResponse() }
    }

    /** 어드민: 책의 태그 목록. 붙인 순서대로 반환한다. 없는 콘텐츠면 404. */
    @Transactional(readOnly = true)
    fun getTags(contentId: Long): List<TagResponse> {
        contentService.getById(contentId)
        return contentTagService.findTagsByContentId(contentId).map { it.toTagResponse() }
    }

    /** 어드민: 책의 태그를 보낸 목록으로 통째로 바꾼다. 중복 ID 는 한 번만 붙이고, 없는 태그 ID 가 있으면 404. */
    @Transactional
    fun replaceTags(contentId: Long, request: ContentTagsUpdateRequest): List<TagResponse> {
        contentService.getById(contentId)
        val tagIds = request.tagIds.distinct()
        if (tagService.findAllByIds(tagIds).size != tagIds.size) {
            throw NoSuchElementException("존재하지 않는 태그입니다.")
        }
        contentTagService.replaceForContent(contentId, tagIds)
        return contentTagService.findTagsByContentId(contentId).map { it.toTagResponse() }
    }

    private fun Tag.toTagResponse() = TagResponse(id = id, name = name)

    private fun ContentQuestion.toResponse() = ContentQuestionResponse(id = id, question = question, sequence = sequence)

    private fun scheduleResponseOf(schedule: Schedule) = ScheduleResponse(
        scheduleId = schedule.id,
        startedAt = schedule.startedAt,
        endedAt = schedule.endedAt,
        memo = schedule.memo,
        schedulePhase = phaseOf(schedule, LocalDateTime.now()),
    )

    /** 어드민 콘텐츠 등록. 스케줄은 만들지 않는다(미예약 상태로 생긴다). ISBN 중복이면 409. */
    @Transactional
    fun createContent(request: ContentCreateRequest): ContentCreateResponse {
        // Kakao 검색 결과는 ISBN이 없을 때 빈 문자열을 준다. unique 제약이 빈 문자열은 중복으로 보므로 null로 저장한다.
        val isbn = request.isbn?.takeIf { it.isNotBlank() }
        if (isbn != null && contentService.existsByIsbn(isbn)) {
            throw BusinessException(ErrorCode.DUPLICATE_CONTENT)
        }

        val content = contentService.create(
            Content(
                categoryType = request.categoryType,
                title = request.title,
                description = request.description,
                coverImageUrl = request.coverImageUrl,
                purchaseUrl = request.purchaseUrl,
                author = request.author,
                publisher = request.publisher,
                isbn = isbn,
                director = request.director,
                runtimeMinutes = request.runtimeMinutes,
            )
        )
        return ContentCreateResponse(id = content.id)
    }

    @Transactional(readOnly = true)
    fun getDetail(contentId: Long): ContentDetailResponse {
        val content = contentService.getById(contentId)
        return ContentDetailResponse(
            id = content.id,
            categoryType = content.categoryType,
            title = content.title,
            description = content.description,
            coverImageUrl = content.coverImageUrl,
            purchaseUrl = content.purchaseUrl,
            author = content.author,
            publisher = content.publisher,
            isbn = content.isbn,
            director = content.director,
            runtimeMinutes = content.runtimeMinutes,
            reviewCount = reviewService.countVisibleByContent(contentId),
            likeCount = contentLikeService.countByContent(contentId),
            averageRating = reviewService.averageRatingByContent(contentId),
            tags = contentTagService.findTagsByContentId(contentId).map { it.toTagResponse() },
        )
    }

    fun getStats(contentId: Long): ContentStatsResponse {
        return ContentStatsResponse(
            reviewCount = reviewService.countVisibleByContent(contentId),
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

    fun getLikeStatuses(userId: Long, contentIds: List<Long>): ContentLikesResponse {
        val likedContentIds = contentLikeService.getLikedContentIds(userId, contentIds)
        return ContentLikesResponse(
            likes = contentIds.associateWith { likedContentIds.contains(it) },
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

    companion object {
        // content_question.question 컬럼 길이와 같다.
        private const val QUESTION_MAX_LENGTH = 128
    }
}
