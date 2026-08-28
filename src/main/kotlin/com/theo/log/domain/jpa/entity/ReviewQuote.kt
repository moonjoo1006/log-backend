package com.theo.log.domain.jpa.entity

import com.theo.log.domain.common.BaseTimeEntity
import jakarta.persistence.*

@Entity
@Table(
    name = "review_quote",
    indexes = [Index(name = "idx_review_quote_review", columnList = "review_id")],
)
class ReviewQuote(
    val reviewId: Long,

    @Column(columnDefinition = "TEXT", nullable = false)
    val quote: String,

    @Column(columnDefinition = "TEXT")
    val reason: String? = null,
) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0
}
