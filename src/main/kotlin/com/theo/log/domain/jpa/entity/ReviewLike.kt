package com.theo.log.domain.jpa.entity

import com.theo.log.domain.common.BaseTimeEntity
import jakarta.persistence.*

@Entity
@Table(
    name = "review_like",
    uniqueConstraints = [UniqueConstraint(columnNames = ["user_id", "review_id"])]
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