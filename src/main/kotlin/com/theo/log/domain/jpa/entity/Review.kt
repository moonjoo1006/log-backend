package com.theo.log.domain.jpa.entity

import com.theo.log.domain.common.BaseTimeEntity
import com.theo.log.domain.common.ReviewStatus
import jakarta.persistence.*

@Entity
@Table(name = "review")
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

) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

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
