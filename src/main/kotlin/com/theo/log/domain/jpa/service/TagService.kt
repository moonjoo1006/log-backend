package com.theo.log.domain.jpa.service

import com.theo.log.domain.jpa.entity.Tag
import com.theo.log.domain.jpa.repository.TagRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class TagService(val tagRepository: TagRepository) {

    @Transactional(readOnly = true)
    fun findAll(): List<Tag> {
        return tagRepository.findAllByOrderByNameAsc()
    }

    @Transactional(readOnly = true)
    fun findAllByIds(ids: Collection<Long>): List<Tag> {
        return tagRepository.findAllById(ids)
    }

    @Transactional(readOnly = true)
    fun getById(id: Long): Tag {
        return tagRepository.findById(id).orElseThrow { NoSuchElementException("존재하지 않는 태그입니다.") }
    }

    /** excludeTagId 를 주면 그 태그 자신은 빼고 본다(이름 변경용). */
    @Transactional(readOnly = true)
    fun existsByName(name: String, excludeTagId: Long? = null): Boolean {
        return if (excludeTagId == null) {
            tagRepository.existsByName(name)
        } else {
            tagRepository.existsByNameAndIdNot(name, excludeTagId)
        }
    }

    @Transactional
    fun create(tag: Tag): Tag {
        return tagRepository.save(tag)
    }

    @Transactional
    fun delete(tag: Tag) {
        tagRepository.delete(tag)
    }
}
