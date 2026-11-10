package com.theo.log.domain.jpa.entity

import com.theo.log.domain.common.BaseTimeEntity
import jakarta.persistence.*

/** 어드민이 관리하는 태그. 책과는 content_tag 로 연결되므로 이름을 바꾸면 붙어 있는 모든 책에 바로 반영된다. */
@Entity
@Table(name = "tag")
class Tag(
    @Column(nullable = false, length = 32, unique = true)
    var name: String,
) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    fun rename(name: String) {
        this.name = name
    }
}
