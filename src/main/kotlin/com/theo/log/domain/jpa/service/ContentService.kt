package com.theo.log.domain.jpa.service

import com.theo.log.domain.common.CategoryType
import com.theo.log.domain.jpa.entity.Content
import com.theo.log.domain.jpa.repository.ContentRepository
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ContentService(val contentRepository: ContentRepository) {

    @Transactional(readOnly = true)
    fun getById(id: Long): Content {
        return contentRepository.findById(id).orElseThrow { NoSuchElementException("존재하지 않는 콘텐츠입니다.") }
    }

    @Transactional(readOnly = true)
    fun findContents(category: CategoryType?, keyword: String?, page: Int, size: Int): Page<Content> {
        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"))
        return contentRepository.findContents(category, keyword, pageable)
    }
}
