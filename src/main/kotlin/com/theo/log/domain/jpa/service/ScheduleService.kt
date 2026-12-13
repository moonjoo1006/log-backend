package com.theo.log.domain.jpa.service

import com.theo.log.domain.jpa.entity.Schedule
import com.theo.log.domain.jpa.repository.ScheduleRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
class ScheduleService(val scheduleRepository: ScheduleRepository) {

    @Transactional(readOnly = true)
    fun findCurrentSchedules(): List<Schedule> {
        return scheduleRepository.findCurrentSchedules(now = LocalDateTime.now())
    }

    @Transactional(readOnly = true)
    fun findCurrentScheduleByContentId(contentId: Long): Schedule? {
        return scheduleRepository.findCurrentScheduleByContentId(contentId, now = LocalDateTime.now())
    }

    @Transactional(readOnly = true)
    fun findByContentId(contentId: Long): Schedule? {
        return scheduleRepository.findByContentId(contentId)
    }

    /** 베스트 리뷰가 선정된 콘텐츠 중 노출 기간이 가장 최근에 끝난 것의 스케줄. */
    @Transactional(readOnly = true)
    fun findLatestWithBestReview(): Schedule? {
        return scheduleRepository.findWithBestReview(PageRequest.of(0, 1)).firstOrNull()
    }

    /** excludeScheduleId 는 수정·재개할 때 자기 자신을 겹침 대상에서 빼기 위한 것. */
    @Transactional(readOnly = true)
    fun existsOverlapped(
        startedAt: LocalDateTime,
        endedAt: LocalDateTime,
        excludeScheduleId: Long? = null,
    ): Boolean {
        return scheduleRepository.existsOverlapped(startedAt, endedAt, excludeScheduleId)
    }

    /** 주어진 기간과 겹치는 스케줄. 중단(OFF) 건도 포함한다. */
    @Transactional(readOnly = true)
    fun findOverlapping(startedAt: LocalDateTime, endedAt: LocalDateTime): List<Schedule> {
        return scheduleRepository.findOverlapping(startedAt, endedAt)
    }

    @Transactional
    fun create(schedule: Schedule): Schedule {
        return scheduleRepository.save(schedule)
    }

    @Transactional(readOnly = true)
    fun findSchedules(page: Int, size: Int): Page<Schedule> {
        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"))
        return scheduleRepository.findAllWithContent(pageable)
    }
}
