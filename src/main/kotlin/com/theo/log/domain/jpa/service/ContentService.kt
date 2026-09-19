package com.theo.log.domain.jpa.service

import com.theo.log.domain.common.CategoryType
import com.theo.log.domain.common.SchedulePhase
import com.theo.log.domain.jpa.entity.Content
import com.theo.log.domain.jpa.repository.ContentRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
class ContentService(val contentRepository: ContentRepository) {

    @Transactional(readOnly = true)
    fun getById(id: Long): Content {
        return contentRepository.findById(id).orElseThrow { NoSuchElementException("존재하지 않는 콘텐츠입니다.") }
    }

    @Transactional(readOnly = true)
    fun existsByIsbn(isbn: String): Boolean {
        return contentRepository.existsByIsbn(isbn)
    }

    @Transactional
    fun create(content: Content): Content {
        return contentRepository.save(content)
    }

    @Transactional(readOnly = true)
    fun findContents(category: CategoryType?, keyword: String?, page: Int, size: Int): Page<Content> {
        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"))
        return contentRepository.findContents(category, keyword, pageable)
    }

    /** 어드민 목록. 정렬이 쿼리에 박혀 있어 Pageable 에는 정렬을 주지 않는다. 각 행은 [Content, Schedule?]. phase 가 null 이면 전체. */
    @Transactional(readOnly = true)
    fun findAdminContents(
        category: CategoryType?,
        keyword: String?,
        phase: SchedulePhase?,
        now: LocalDateTime,
        page: Int,
        size: Int,
    ): Page<Array<Any?>> {
        return contentRepository.findAdminContents(category, keyword, phase?.sortOrder, now, PageRequest.of(page, size))
    }
}
