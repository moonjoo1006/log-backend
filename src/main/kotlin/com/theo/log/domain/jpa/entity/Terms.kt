package com.theo.log.domain.jpa.entity

import com.theo.log.domain.common.BaseTimeEntity
import com.theo.log.domain.common.TermsStatus
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "terms")
class Terms(
    @Column(nullable = false, length = 128)
    var title: String,

    // 약관 전문 링크. 만 14세 확인처럼 전문이 없는 약관은 null.
    @Column(length = 512)
    var url: String? = null,

    @Column(nullable = false)
    val required: Boolean,

    @Column(nullable = false)
    var startedAt: LocalDateTime,

    @Column
    var endedAt: LocalDateTime,

    @Column(nullable = false)
    var sequence: Int = 0,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    var status: TermsStatus = TermsStatus.ACTIVE,
) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    fun update(title: String, url: String?, startedAt: LocalDateTime, endedAt: LocalDateTime, sequence: Int) {
        this.title = title
        this.url = url
        this.startedAt = startedAt
        this.endedAt = endedAt
        this.sequence = sequence
    }

    fun changeStatus(status: TermsStatus) {
        this.status = status
    }
}