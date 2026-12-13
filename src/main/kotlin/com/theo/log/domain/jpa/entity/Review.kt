package com.theo.log.domain.jpa.entity

import com.theo.log.domain.common.BaseTimeEntity
import com.theo.log.domain.common.ReviewStatus
import jakarta.persistence.*

@Entity
@Table(
    name = "review",
    indexes = [
        Index(name = "idx_review_user_status", columnList = "user_id, status"),
        Index(name = "idx_review_content_status", columnList = "content_id, status"),
    ],
)
class Review(
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    val user: User,

    // challenge.content와 중복이지만 content 기준 조회를 위한 비정규화
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "content_id", nullable = false)
    val content: Content,

    @Column(name = "comment", columnDefinition = "TEXT")
    var comment: String? = null,

    @Column(length = 512)
    var shortComment: String? = null,

    var rating: Byte? = null,

    @Column(nullable = false)
    val visible: Boolean = true,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    var status: ReviewStatus = ReviewStatus.DRAFT,

    // 어드민이 기간 종료 후 선정한 베스트 리뷰. 기간 내 최다 좋아요가 동점이면 여러 개일 수 있다.
    @Column(name = "is_best", nullable = false)
    var best: Boolean = false,

) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    /** 조회 쿼리가 PUBLISHED만 통과시키므로 상태를 바꾸면 앱에서 보이지 않는다. */
    fun changeStatus(status: ReviewStatus) {
        this.status = status
    }

    fun changeBest(best: Boolean) {
        this.best = best
    }

    fun update(
        shortComment: String?,
        rating: Byte?,
        comment: String?,
        status: ReviewStatus,
    ) {
        this.shortComment = shortComment
        this.rating = rating
        this.comment = comment
        this.status = status
    }
}
