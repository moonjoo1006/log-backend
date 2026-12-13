package com.theo.log.domain.jpa.service

import com.theo.log.domain.common.CategoryType
import com.theo.log.domain.common.ReviewStatus
import com.theo.log.domain.common.UserStatus
import com.theo.log.domain.jpa.entity.Content
import com.theo.log.domain.jpa.entity.Review
import com.theo.log.domain.jpa.entity.User
import com.theo.log.domain.jpa.repository.ReviewRepository
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReviewServiceTest {

    private val reviewRepository = mock(ReviewRepository::class.java)
    private val reviewService = ReviewService(reviewRepository)

    @Test
    fun `평균 별점은 작성 완료 리뷰만으로 계산한다`() {
        given(reviewRepository.averageRatingByContentId(1L, ReviewStatus.PUBLISHED)).willReturn(4.5)

        assertEquals(4.5, reviewService.averageRatingByContent(1L))
    }

    @Test
    fun `베스트를 다시 선정하면 기존 베스트는 해제되고 새 리뷰만 베스트가 된다`() {
        val oldBest = review(best = true)
        val newBest = review()
        given(reviewRepository.findByContent_IdAndBestTrue(1L)).willReturn(listOf(oldBest))
        given(reviewRepository.findAllById(listOf(5L))).willReturn(listOf(newBest))

        reviewService.replaceBest(1L, listOf(5L))

        assertFalse(oldBest.best)
        assertTrue(newBest.best)
    }

    @Test
    fun `다시 선정해도 같은 리뷰가 뽑히면 베스트가 유지된다`() {
        val best = review(best = true)
        given(reviewRepository.findByContent_IdAndBestTrue(1L)).willReturn(listOf(best))
        given(reviewRepository.findAllById(listOf(5L))).willReturn(listOf(best))

        reviewService.replaceBest(1L, listOf(5L))

        assertTrue(best.best)
    }

    private fun review(best: Boolean = false) = Review(
        user = User(appUserId = 1L, nickname = "테오", status = UserStatus.JOIN),
        content = Content(categoryType = CategoryType.BOOK, title = "사피엔스"),
        status = ReviewStatus.PUBLISHED,
        best = best,
    )
}
