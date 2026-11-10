package com.theo.log.domain.jpa.service

import com.theo.log.domain.common.ReviewStatus
import com.theo.log.domain.jpa.repository.ReviewRepository
import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.Mockito.mock
import kotlin.test.assertEquals

class ReviewServiceTest {

    private val reviewRepository = mock(ReviewRepository::class.java)
    private val reviewService = ReviewService(reviewRepository)

    @Test
    fun `평균 별점은 작성 완료 리뷰만으로 계산한다`() {
        given(reviewRepository.averageRatingByContentId(1L, ReviewStatus.PUBLISHED)).willReturn(4.5)

        assertEquals(4.5, reviewService.averageRatingByContent(1L))
    }
}
