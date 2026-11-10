package com.theo.log.application

import com.theo.log.controller.request.UserSignUpRequest
import com.theo.log.controller.request.UserUpdateRequest
import com.theo.log.domain.common.UserStatus
import com.theo.log.domain.exception.BusinessException
import com.theo.log.domain.exception.ErrorCode
import com.theo.log.domain.jpa.entity.User
import com.theo.log.domain.jpa.service.ContentLikeService
import com.theo.log.domain.jpa.service.ReviewCommentLikeService
import com.theo.log.domain.jpa.service.ReviewCommentService
import com.theo.log.domain.jpa.service.ReviewLikeService
import com.theo.log.domain.jpa.service.TermsAgreementService
import com.theo.log.domain.jpa.service.TermsService
import com.theo.log.domain.jpa.service.UserService
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito
import org.mockito.Mockito.inOrder
import org.mockito.Mockito.mock
import org.mockito.Mockito.verifyNoInteractions
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotSame
import kotlin.test.assertNull

class UserApplicationTest {

    private val userService = mock(UserService::class.java)
    private val reviewApplication = mock(ReviewApplication::class.java)
    private val reviewCommentService = mock(ReviewCommentService::class.java)
    private val reviewLikeService = mock(ReviewLikeService::class.java)
    private val reviewCommentLikeService = mock(ReviewCommentLikeService::class.java)
    private val contentLikeService = mock(ContentLikeService::class.java)
    private val userApplication = UserApplication(
        userService = userService,
        termsAgreementService = mock(TermsAgreementService::class.java),
        termsService = mock(TermsService::class.java),
        reviewApplication = reviewApplication,
        reviewCommentService = reviewCommentService,
        reviewLikeService = reviewLikeService,
        reviewCommentLikeService = reviewCommentLikeService,
        contentLikeService = contentLikeService,
    )

    private fun givenUser(status: UserStatus = UserStatus.JOIN) = User(
        appUserId = 1001L,
        nickname = "기존닉네임",
        status = status,
        email = "theo@example.com",
        profileImageUrl = "https://example.com/old.jpg",
    ).also { given(userService.getById(1L)).willReturn(it) }

    @Test
    fun `닉네임과 프로필 이미지를 함께 변경한다`() {
        val user = givenUser()

        val response = userApplication.updateMe(
            1L,
            UserUpdateRequest(nickname = "새닉네임", profileImageUrl = "https://example.com/new.jpg"),
        )

        assertEquals("새닉네임", user.nickname)
        assertEquals("https://example.com/new.jpg", user.profileImageUrl)
        assertEquals("새닉네임", response.nickname)
        assertEquals("https://example.com/new.jpg", response.profileImageUrl)
    }

    @Test
    fun `프로필 이미지만 보내면 닉네임은 유지된다`() {
        val user = givenUser()

        val response = userApplication.updateMe(
            1L,
            UserUpdateRequest(profileImageUrl = "https://example.com/new.jpg"),
        )

        assertEquals("기존닉네임", user.nickname)
        assertEquals("https://example.com/new.jpg", response.profileImageUrl)
    }

    @Test
    fun `닉네임만 보내면 프로필 이미지는 유지된다`() {
        val user = givenUser()

        val response = userApplication.updateMe(1L, UserUpdateRequest(nickname = "새닉네임"))

        assertEquals("https://example.com/old.jpg", user.profileImageUrl)
        assertEquals("새닉네임", response.nickname)
        assertEquals("https://example.com/old.jpg", response.profileImageUrl)
    }

    @Test
    fun `탈퇴하면 상태가 WITHDRAW로 바뀌고 개인정보가 마스킹된다`() {
        val user = givenUser()

        userApplication.withdraw(1L)

        assertEquals(UserStatus.WITHDRAW, user.status)
        assertNull(user.email)
        assertNull(user.profileImageUrl)
        assertEquals("탈퇴한 회원", user.nickname)
    }

    @Test
    fun `이미 탈퇴한 유저가 다시 탈퇴를 요청하면 ALREADY_WITHDRAWN 예외가 발생한다`() {
        givenUser(status = UserStatus.WITHDRAW)

        val e = assertFailsWith<BusinessException> { userApplication.withdraw(1L) }

        assertEquals(ErrorCode.ALREADY_WITHDRAWN, e.errorCode)
        verifyNoInteractions(reviewApplication, reviewCommentService, reviewLikeService, reviewCommentLikeService, contentLikeService)
    }

    @Test
    fun `탈퇴하면 리뷰를 먼저 지우고 남의 리뷰에 쓴 댓글과 누른 좋아요를 지운다`() {
        givenUser()

        userApplication.withdraw(1L)

        val order = inOrder(reviewApplication, reviewCommentService)
        order.verify(reviewApplication).deleteAllByUser(1L)
        order.verify(reviewCommentService).deleteByUser(1L)
        Mockito.verify(reviewLikeService).deleteByUser(1L)
        Mockito.verify(reviewCommentLikeService).deleteByUser(1L)
        Mockito.verify(contentLikeService).deleteByUser(1L)
    }

    @Test
    fun `어드민 회원 목록은 회원 정보와 전체 건수를 함께 내려준다`() {
        val joined = User(
            appUserId = 1001L,
            nickname = "테오",
            status = UserStatus.JOIN,
            email = "theo@example.com",
            profileImageUrl = "https://example.com/theo.jpg",
        )
        val withdrawn = User(appUserId = 1002L, nickname = "떠난회원", status = UserStatus.JOIN)
            .also { it.withdraw() }
        given(userService.findUsers(0, 20)).willReturn(PageImpl(listOf(joined, withdrawn), PageRequest.of(0, 20), 42))

        val page = userApplication.getAdminUsers(0, 20)

        assertEquals(42, page.totalElements)
        val first = page.content[0]
        assertEquals(1001L, first.appUserId)
        assertEquals("테오", first.nickname)
        assertEquals(UserStatus.JOIN, first.status)
        assertEquals("theo@example.com", first.email)
        assertEquals("https://example.com/theo.jpg", first.profileImageUrl)
        // 탈퇴 회원은 마스킹된 값이 그대로 내려간다
        val second = page.content[1]
        assertEquals(UserStatus.WITHDRAW, second.status)
        assertEquals("탈퇴한 회원", second.nickname)
        assertNull(second.email)
    }

    @Test
    fun `탈퇴한 유저가 재가입하면 같은 appUserId로 새 유저를 저장한다`() {
        val withdrawn = User(appUserId = 1001L, nickname = "옛닉네임", status = UserStatus.JOIN)
            .also { it.withdraw() }
        given(userService.findByAppUserId(1001L)).willReturn(withdrawn)
        var saved: User? = null
        given(userService.save(anyUser())).willAnswer { it.getArgument<User>(0).also { user -> saved = user } }

        userApplication.signUp(signUpRequest())

        assertNotSame(withdrawn, saved)
        assertEquals(1001L, saved?.appUserId)
        assertEquals("새닉네임", saved?.nickname)
        assertEquals(UserStatus.JOIN, saved?.status)
        assertEquals(UserStatus.WITHDRAW, withdrawn.status)
    }

    @Test
    fun `가입 상태인 유저가 다시 가입하면 DUPLICATE_USER 예외가 발생한다`() {
        given(userService.findByAppUserId(1001L))
            .willReturn(User(appUserId = 1001L, nickname = "기존닉네임", status = UserStatus.JOIN))

        val e = assertFailsWith<BusinessException> { userApplication.signUp(signUpRequest()) }

        assertEquals(ErrorCode.DUPLICATE_USER, e.errorCode)
    }

    @Test
    fun `가입 중인 다른 유저가 쓰는 닉네임으로 가입하면 DUPLICATE_NICKNAME 예외가 발생한다`() {
        given(userService.isNicknameTaken("새닉네임")).willReturn(true)

        val e = assertFailsWith<BusinessException> { userApplication.signUp(signUpRequest()) }

        assertEquals(ErrorCode.DUPLICATE_NICKNAME, e.errorCode)
        Mockito.verify(userService, Mockito.never()).save(anyUser())
    }

    @Test
    fun `다른 유저가 쓰는 닉네임으로 변경하면 DUPLICATE_NICKNAME 예외가 발생하고 닉네임은 그대로다`() {
        val user = givenUser()
        given(userService.isNicknameTaken("새닉네임", user.id)).willReturn(true)

        val e = assertFailsWith<BusinessException> {
            userApplication.updateMe(1L, UserUpdateRequest(nickname = "새닉네임"))
        }

        assertEquals(ErrorCode.DUPLICATE_NICKNAME, e.errorCode)
        assertEquals("기존닉네임", user.nickname)
    }

    @Test
    fun `닉네임 없이 프로필 이미지만 바꾸면 닉네임 중복을 검사하지 않는다`() {
        givenUser()

        userApplication.updateMe(1L, UserUpdateRequest(profileImageUrl = "https://example.com/new.jpg"))

        Mockito.verify(userService, Mockito.never()).isNicknameTaken(Mockito.anyString(), Mockito.anyLong())
    }

    private fun signUpRequest() = UserSignUpRequest(
        appUserId = 1001L,
        nickname = "새닉네임",
        email = null,
        profileImageUrl = null,
    )

    /**
     * Mockito의 any() 매처는 null을 돌려줘 Kotlin 비널 파라미터에 넣을 수 없다.
     * 매처만 등록하고 값은 더미를 반환한다.
     */
    private fun anyUser(): User {
        Mockito.any(User::class.java)
        return User(appUserId = 0L, nickname = "", status = UserStatus.JOIN)
    }
}
