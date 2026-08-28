package com.theo.log.domain.jpa.entity

import com.theo.log.domain.common.BaseTimeEntity
import jakarta.persistence.*

@Entity
@Table(
    name = "review_like",
    uniqueConstraints = [UniqueConstraint(columnNames = ["user_id", "review_id"])],
    // uq_review_like는 선두가 user_id라 review_id 단독 집계(좋아요 수)에서 못 탄다
    indexes = [Index(name = "idx_review_like_review", columnList = "review_id")],
)
class ReviewLike(
    @Column(name = "user_id", nullable = false)
    val userId: Long,

    @Column(name = "review_id", nullable = false)
    val reviewId: Long,

) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0
}