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
) {

    @Transactional
    fun signUp(request: UserSignUpRequest): UserSignUpResponse {
        validateRequiredTermsAgreed(request.agreedTermsIds.orEmpty())

        val existingUser = userService.findByAppUserId(request.appUserId)

        val user = when (existingUser?.status) {
            UserStatus.JOIN -> throw BusinessException(ErrorCode.DUPLICATE_USER)
            UserStatus.WITHDRAW -> {
                existingUser.reJoin(
                    nickname = request.nickname,
                    email = request.email,
                    profileImageUrl = request.profileImageUrl,
                )
                existingUser
            }
            null -> userService.save(
                User(
                    appUserId = request.appUserId,
                    nickname = request.nickname,
                    email = request.email,
                    profileImageUrl = request.profileImageUrl,
                    status = UserStatus.JOIN,
                )
            )
        }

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

    @Transactional
    fun withdraw(userId: Long) {
        val user = userService.getById(userId)
        if (user.status == UserStatus.WITHDRAW) {
            throw BusinessException(ErrorCode.ALREADY_WITHDRAWN)
        }
        user.withdraw()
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