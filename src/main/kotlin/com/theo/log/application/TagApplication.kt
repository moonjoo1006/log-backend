package com.theo.log.application

import com.theo.log.controller.request.TagRequest
import com.theo.log.controller.response.AdminTagListItemResponse
import com.theo.log.domain.exception.BusinessException
import com.theo.log.domain.exception.ErrorCode
import com.theo.log.domain.jpa.entity.Tag
import com.theo.log.domain.jpa.service.ContentTagService
import com.theo.log.domain.jpa.service.TagService
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class TagApplication(
    val tagService: TagService,
    val contentTagService: ContentTagService,
) {

    /** 어드민 태그 목록. 이름순이며, 태그마다 붙은 책 수를 함께 내려준다. */
    @Transactional(readOnly = true)
    fun getAdminTags(): List<AdminTagListItemResponse> {
        val counts = contentTagService.countByTag()
        return tagService.findAll().map { it.toAdminResponse(counts[it.id] ?: 0L) }
    }

    /** 태그 등록. 같은 이름이 있으면 409. */
    @Transactional
    fun createTag(request: TagRequest): AdminTagListItemResponse {
        val name = request.name.trim()
        if (tagService.existsByName(name)) {
            throw BusinessException(ErrorCode.DUPLICATE_TAG)
        }
        return tagService.create(Tag(name = name)).toAdminResponse(0L)
    }

    /** 태그 이름 변경. 자기 자신을 뺀 다른 태그와 이름이 같으면 409. */
    @Transactional
    fun updateTag(tagId: Long, request: TagRequest): AdminTagListItemResponse {
        val tag = tagService.getById(tagId)
        val name = request.name.trim()
        if (tagService.existsByName(name, excludeTagId = tag.id)) {
            throw BusinessException(ErrorCode.DUPLICATE_TAG)
        }
        tag.rename(name)
        return tag.toAdminResponse(contentTagService.countByTag()[tag.id] ?: 0L)
    }

    /** 태그 삭제. 책에 붙어 있어도 막지 않고 연결(content_tag)까지 함께 지운다. */
    @Transactional
    fun deleteTag(tagId: Long) {
        val tag = tagService.getById(tagId)
        contentTagService.deleteByTagId(tag.id)
        tagService.delete(tag)
    }

    private fun Tag.toAdminResponse(contentCount: Long) = AdminTagListItemResponse(
        id = id,
        name = name,
        contentCount = contentCount,
        createdAt = createdAt,
    )
}
