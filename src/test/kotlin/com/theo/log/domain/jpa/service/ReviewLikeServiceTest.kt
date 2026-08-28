package com.theo.log.domain.jpa.service

import com.theo.log.domain.jpa.repository.ReviewLikeRepository
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import org.mockito.Mockito.verifyNoInteractions
import kotlin.test.assertEquals

class ReviewLikeServiceTest {

    private val reviewLikeRepository = mock(ReviewLikeRepository::class.java)
    private val reviewLikeService = ReviewLikeService(reviewLikeRepository)

    @Test
    fun `countByReviews는 GROUP BY 결과를 reviewId 기준 Map으로 변환한다`() {
        given(reviewLikeRepository.countGroupByReviewIds(listOf(1L, 2L, 3L)))
            .willReturn(listOf(arrayOf<Any>(1L, 5L), arrayOf<Any>(3L, 2L)))

        val result = reviewLikeService.countByReviews(listOf(1L, 2L, 3L))

        // 좋아요가 0인 리뷰 2는 결과에 없다 — 호출 측에서 0으로 처리해야 한다
        assertEquals(mapOf(1L to 5L, 3L to 2L), result)
    }

    @Test
    fun `countByReviews는 reviewIds가 비면 쿼리 없이 빈 Map을 반환한다`() {
        assertEquals(emptyMap(), reviewLikeService.countByReviews(emptyList()))
        verifyNoInteractions(reviewLikeRepository)
    }

    @Test
    fun `findLikedReviewIds는 좋아요한 리뷰 ID만 Set으로 반환한다`() {
        given(reviewLikeRepository.findLikedReviewIds(9L, listOf(1L, 2L, 3L)))
            .willReturn(listOf(1L, 3L))

        assertEquals(setOf(1L, 3L), reviewLikeService.findLikedReviewIds(9L, listOf(1L, 2L, 3L)))
    }

    @Test
    fun `findLikedReviewIds는 reviewIds가 비면 쿼리 없이 빈 Set을 반환한다`() {
        assertEquals(emptySet(), reviewLikeService.findLikedReviewIds(9L, emptyList()))
        verifyNoInteractions(reviewLikeRepository)
    }
}
