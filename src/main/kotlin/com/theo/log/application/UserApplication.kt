package com.theo.log.application

import com.theo.log.controller.request.UserSignUpRequest
import com.theo.log.controller.request.UserUpdateRequest
import com.theo.log.controller.response.AdminUserListItemResponse
import com.theo.log.controller.response.UserCheckResponse
import com.theo.log.controller.response.UserInfoResponse
import com.theo.log.controller.response.UserSignUpResponse
import com.theo.log.domain.common.UserStatus
import com.theo.log.domain.exception.BusinessException
import com.theo.log.domain.exception.ErrorCode
import com.theo.log.domain.jpa.entity.TermsAgreement
import com.theo.log.domain.jpa.entity.User
import com.theo.log.domain.jpa.service.ContentLikeService
import com.theo.log.domain.jpa.service.ReviewCommentLikeService
import com.theo.log.domain.jpa.service.ReviewCommentService
import com.theo.log.domain.jpa.service.ReviewLikeService
import com.theo.log.domain.jpa.service.TermsAgreementService
import com.theo.log.domain.jpa.service.TermsService
import com.theo.log.domain.jpa.service.UserService
import org.springframework.data.domain.Page
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class UserApplication(
    val userService: UserService,
    val termsAgreementService: TermsAgreementService,
    val termsService: TermsService,
    val reviewApplication: ReviewApplication,
    val reviewCommentService: ReviewCommentService,
    val reviewLikeService: ReviewLikeService,
    val reviewCommentLikeService: ReviewCommentLikeService,
    val contentLikeService: ContentLikeService,
) {

    @Transactional
    fun signUp(request: UserSignUpRequest): UserSignUpResponse {
        validateRequiredTermsAgreed(request.agreedTermsIds.orEmpty())

        val existingUser = userService.findByAppUserId(request.appUserId)

        if (existingUser?.status == UserStatus.JOIN) {
            throw BusinessException(ErrorCode.DUPLICATE_USER)
        }
        if (userService.isNicknameTaken(request.nickname)) {
            throw BusinessException(ErrorCode.DUPLICATE_NICKNAME)
        }

        // 탈퇴한 유저의 재가입도 새 행으로 저장해 내부 id를 새로 발급한다.
        val user = userService.save(
            User(
                appUserId = request.appUserId,
                nickname = request.nickname,
                email = request.email,
                profileImageUrl = request.profileImageUrl,
                status = UserStatus.JOIN,
            )
        )

        termsAgreementService.saveAll(
            request.agreedTermsIds.orEmpty().map { termsId ->
                TermsAgreement(
                    userId = user.id,
                    termsId = termsId,
                    agreed = true,
                )
            }
        )

        return UserSignUpResponse(
            id = user.id,
            appUserId = user.appUserId,
            nickname = user.nickname,
        )
    }

    private fun validateRequiredTermsAgreed(agreedTermsIds: List<Long>) {
        val requiredTermsIds = termsService.findActiveTerms()
            .filter { it.required }
            .map { it.id }
        if (!agreedTermsIds.containsAll(requiredTermsIds)) {
            throw BusinessException(ErrorCode.REQUIRED_TERMS_NOT_AGREED)
        }
    }

    @Transactional(readOnly = true)
    fun getMe(userId: Long): UserInfoResponse {
        val user = userService.getById(userId)
        return UserInfoResponse(
            id = user.id,
            appUserId = user.appUserId,
            nickname = user.nickname,
            email = user.email,
            profileImageUrl = user.profileImageUrl,
            status = user.status,
        )
    }

    @Transactional
    fun updateMe(userId: Long, request: UserUpdateRequest): UserInfoResponse {
        val user = userService.getById(userId)
        if (request.nickname != null && userService.isNicknameTaken(request.nickname, excludeUserId = user.id)) {
            throw BusinessException(ErrorCode.DUPLICATE_NICKNAME)
        }
        user.updateProfile(request.nickname, request.profileImageUrl)
        return UserInfoResponse(
            id = user.id,
            appUserId = user.appUserId,
            nickname = user.nickname,
            email = user.email,
            profileImageUrl = user.profileImageUrl,
            status = user.status,
        )
    }

    /**
     * 유저 행은 마스킹만 하고, 그 유저가 쓴 리뷰·댓글과 누른 좋아요는 행째 지운다.
     * 약관 동의 이력과 그 유저가 접수한 신고는 남긴다.
     */
    @Transactional
    fun withdraw(userId: Long) {
        val user = userService.getById(userId)
        if (user.status == UserStatus.WITHDRAW) {
            throw BusinessException(ErrorCode.ALREADY_WITHDRAWN)
        }
        // 삭제보다 먼저 바꾼다. 리뷰 삭제 중 clearAutomatically 쿼리가 영속성 컨텍스트를 비우면
        // 그 뒤의 변경은 저장되지 않는다(비우기 직전 flush 되므로 먼저 바꾼 값은 남는다).
        user.withdraw()
        // 리뷰를 먼저 지워야 남의 댓글까지 리뷰와 함께 정리되고, 아래는 남의 리뷰에 남긴 흔적만 남는다
        reviewApplication.deleteAllByUser(userId)
        reviewCommentService.deleteByUser(userId)
        reviewLikeService.deleteByUser(userId)
        reviewCommentLikeService.deleteByUser(userId)
        contentLikeService.deleteByUser(userId)
    }

    @Transactional(readOnly = true)
    fun check(appUserId: Long): UserCheckResponse {
        val user = userService.findByAppUserId(appUserId)
        return UserCheckResponse(
            registered = user?.status == UserStatus.JOIN,
            userId = user?.id,
            status = user?.status,
        )
    }

    /** 어드민 회원 목록. 최근 가입순(ID 내림차순)이며 탈퇴한 회원도 포함한다. */
    @Transactional(readOnly = true)
    fun getAdminUsers(page: Int, size: Int): Page<AdminUserListItemResponse> {
        return userService.findUsers(page, size).map { user ->
            AdminUserListItemResponse(
                id = user.id,
                appUserId = user.appUserId,
                nickname = user.nickname,
                status = user.status,
                email = user.email,
                profileImageUrl = user.profileImageUrl,
                createdAt = user.createdAt,
            )
        }
    }
}