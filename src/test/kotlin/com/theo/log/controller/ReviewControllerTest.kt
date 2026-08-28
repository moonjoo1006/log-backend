package com.theo.log.controller

import com.theo.log.application.ReviewApplication
import com.theo.log.controller.response.UserReviewResponse
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import java.time.LocalDateTime

class ReviewControllerTest {

    private val reviewApplication = mock(ReviewApplication::class.java)
    private val mockMvc = MockMvcBuilders.standaloneSetup(ReviewController(reviewApplication)).build()

    @Test
    fun `특정 유저 리뷰 목록 조회 시 X-User-Id가 있으면 조회자 기준 isLiked를 반영한다`() {
        given(reviewApplication.getUserReviews(9L, 1L)).willReturn(listOf(userReview(isLiked = true)))

        mockMvc.get("/reviews/users/{userId}", 1L) {
            header("X-User-Id", 9L)
        }.andExpect {
            status { isOk() }
            jsonPath("$[0].isLiked") { value(true) }
        }
    }

    @Test
    fun `특정 유저 리뷰 목록 조회 시 X-User-Id가 없으면 isLiked는 false다`() {
        given(reviewApplication.getUserReviews(null, 1L)).willReturn(listOf(userReview(isLiked = false)))

        mockMvc.get("/reviews/users/{userId}", 1L)
            .andExpect {
                status { isOk() }
                jsonPath("$[0].isLiked") { value(false) }
            }
    }

    private fun userReview(isLiked: Boolean) = UserReviewResponse(
        reviewId = 100L,
        contentId = 10L,
        contentTitle = "책 제목",
        contentAuthor = "작가",
        contentCoverImageUrl = null,
        shortComment = "한줄평",
        rating = 5,
        likeCount = 1L,
        commentCount = 0L,
        isLiked = isLiked,
        quotes = emptyList(),
        questions = emptyList(),
        createdAt = LocalDateTime.of(2026, 1, 1, 0, 0),
    )
}
