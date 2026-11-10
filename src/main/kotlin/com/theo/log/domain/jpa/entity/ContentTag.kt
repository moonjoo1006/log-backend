package com.theo.log.domain.jpa.entity

import com.theo.log.domain.common.BaseTimeEntity
import jakarta.persistence.*

/** 책에 붙은 태그. 책의 태그는 통째로 지우고 다시 저장하므로, id 순서가 곧 어드민이 고른 노출 순서다. */
@Entity
@Table(
    name = "content_tag",
    uniqueConstraints = [UniqueConstraint(name = "uq_content_tag", columnNames = ["content_id", "tag_id"])],
    indexes = [Index(name = "idx_content_tag_tag", columnList = "tag_id, content_id")],
)
class ContentTag(
    @Column(nullable = false)
    val contentId: Long,

    @Column(nullable = false)
    val tagId: Long,
) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0
}
