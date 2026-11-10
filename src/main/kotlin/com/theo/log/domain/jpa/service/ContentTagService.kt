package com.theo.log.domain.jpa.service

import com.theo.log.domain.jpa.entity.ContentTag
import com.theo.log.domain.jpa.entity.Tag
import com.theo.log.domain.jpa.repository.ContentTagRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ContentTagService(val contentTagRepository: ContentTagRepository) {

    /** 책 ID 별 태그 목록을 쿼리 한 번으로 모은다. 태그가 없는 책은 맵에 없다. */
    @Transactional(readOnly = true)
    fun findTagsByContentIds(contentIds: Collection<Long>): Map<Long, List<Tag>> {
        if (contentIds.isEmpty()) return emptyMap()
        return contentTagRepository.findTagRowsByContentIds(contentIds)
            .groupBy({ it[0] as Long }, { it[1] as Tag })
    }

    @Transactional(readOnly = true)
    fun findTagsByContentId(contentId: Long): List<Tag> {
        return findTagsByContentIds(listOf(contentId))[contentId].orEmpty()
    }

    /** 태그 ID 별 붙은 책 수. 어디에도 안 붙은 태그는 맵에 없다. */
    @Transactional(readOnly = true)
    fun countByTag(): Map<Long, Long> {
        return contentTagRepository.countGroupByTagId().associate { it[0] as Long to it[1] as Long }
    }

    /** 그 책의 태그를 통째로 바꾼다. 목록 순서가 곧 노출 순서다. */
    @Transactional
    fun replaceForContent(contentId: Long, tagIds: List<Long>) {
        contentTagRepository.deleteByContentId(contentId)
        if (tagIds.isEmpty()) return
        contentTagRepository.saveAll(tagIds.map { ContentTag(contentId = contentId, tagId = it) })
    }

    @Transactional
    fun deleteByTagId(tagId: Long) {
        contentTagRepository.deleteByTagId(tagId)
    }
}
