package com.theo.log.domain.jpa.entity

import com.theo.log.domain.common.BaseTimeEntity
import com.theo.log.domain.common.CommentStatus
import jakarta.persistence.*

@Entity
@Table(
    name = "review_comment",
    indexes = [Index(name = "idx_review_comment_review_status", columnList = "review_id, status")],
)
class ReviewComment(
    @Column(name = "review_id", nullable = false)
    val reviewId: Long,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    val user: User,

    @Column(columnDefinition = "TEXT", nullable = false)
    val content: String,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    var status: CommentStatus = CommentStatus.ACTIVE,

) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    /** 조회 쿼리가 ACTIVE만 통과시키므로 상태를 바꾸면 앱에서 보이지 않는다. */
    fun changeStatus(status: CommentStatus) {
        this.status = status
    }
}