package com.theo.log.domain.jpa.entity

import com.theo.log.domain.common.BaseTimeEntity
import com.theo.log.domain.common.TermsStatus
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "terms")
class Terms(
    @Column(nullable = false, length = 128)
    val content: String,

    // 약관 전문 링크. 만 14세 확인처럼 전문이 없는 약관은 null.
    @Column(length = 512)
    val url: String? = null,

    @Column(nullable = false)
    val required: Boolean,

    @Column(nullable = false)
    val startedAt: LocalDateTime,

    @Column
    val endedAt: LocalDateTime,

    @Column(nullable = false)
    val sequence: Int = 0,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    var status: TermsStatus = TermsStatus.ACTIVE,
) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    fun changeStatus(status: TermsStatus) {
        this.status = status
    }
}