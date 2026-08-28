package com.theo.log.domain.jpa.entity

import com.theo.log.domain.common.BaseTimeEntity
import com.theo.log.domain.common.ScheduleStatus
import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "schedule")
class Schedule(
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "content_id", nullable = false)
    val content: Content,

    @Column(nullable = false)
    var startedAt: LocalDateTime,

    @Column(nullable = false)
    var endedAt: LocalDateTime,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    var status: ScheduleStatus = ScheduleStatus.ON,

    @Column(length = 200)
    var memo: String? = null,
) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    fun updatePeriod(startedAt: LocalDateTime, endedAt: LocalDateTime, memo: String?) {
        this.startedAt = startedAt
        this.endedAt = endedAt
        this.memo = memo
    }

    fun changeStatus(status: ScheduleStatus) {
        this.status = status
    }
}
