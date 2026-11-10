package com.theo.log.application

import com.theo.log.controller.request.TagRequest
import com.theo.log.domain.exception.BusinessException
import com.theo.log.domain.exception.ErrorCode
import com.theo.log.domain.jpa.entity.Tag
import com.theo.log.domain.jpa.service.ContentTagService
import com.theo.log.domain.jpa.service.TagService
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.BDDMockito.given
import org.mockito.Mockito
import org.mockito.Mockito.inOrder
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TagApplicationTest {

    private val tagService = mock(TagService::class.java)
    private val contentTagService = mock(ContentTagService::class.java)
    private val tagApplication = TagApplication(tagService = tagService, contentTagService = contentTagService)

    /** Mockito matcher/captor를 Kotlin non-null 파라미터 자리에 쓰기 위한 헬퍼. */
    private fun <T> anyArg(): T = Mockito.any()

    @Test
    fun `태그 목록은 태그마다 붙은 책 수를 내려주고 안 붙은 태그는 0이다`() {
        given(tagService.findAll()).willReturn(listOf(Tag(name = "소설")))
        given(contentTagService.countByTag()).willReturn(emptyMap())

        val tags = tagApplication.getAdminTags()

        assertEquals("소설", tags[0].name)
        assertEquals(0L, tags[0].contentCount)
    }

    @Test
    fun `태그를 등록하면 앞뒤 공백을 지우고 저장한다`() {
        given(tagService.create(anyArg())).willAnswer { it.arguments[0] as Tag }

        tagApplication.createTag(TagRequest(name = "  소설 "))

        val captor: ArgumentCaptor<Tag> = ArgumentCaptor.forClass(Tag::class.java)
        verify(tagService).create(captor.capture() ?: Tag(name = ""))
        assertEquals("소설", captor.value.name)
    }

    @Test
    fun `같은 이름의 태그가 있으면 등록 시 DUPLICATE_TAG 예외가 발생한다`() {
        given(tagService.existsByName("소설")).willReturn(true)

        val e = assertFailsWith<BusinessException> { tagApplication.createTag(TagRequest(name = "소설")) }

        assertEquals(ErrorCode.DUPLICATE_TAG, e.errorCode)
        verify(tagService, never()).create(anyArg())
    }

    @Test
    fun `다른 태그와 이름이 같으면 이름 변경 시 DUPLICATE_TAG 예외가 발생하고 이름은 그대로다`() {
        val tag = Tag(name = "소설")
        given(tagService.getById(1L)).willReturn(tag)
        given(tagService.existsByName("에세이", tag.id)).willReturn(true)

        val e = assertFailsWith<BusinessException> { tagApplication.updateTag(1L, TagRequest(name = "에세이")) }

        assertEquals(ErrorCode.DUPLICATE_TAG, e.errorCode)
        assertEquals("소설", tag.name)
    }

    @Test
    fun `이름 변경은 자기 자신을 빼고 중복을 검사한다`() {
        val tag = Tag(name = "소설")
        given(tagService.getById(1L)).willReturn(tag)

        tagApplication.updateTag(1L, TagRequest(name = "장편소설"))

        verify(tagService).existsByName("장편소설", tag.id)
        assertEquals("장편소설", tag.name)
    }

    @Test
    fun `태그를 삭제하면 책과의 연결을 먼저 지우고 태그를 지운다`() {
        val tag = Tag(name = "소설")
        given(tagService.getById(1L)).willReturn(tag)

        tagApplication.deleteTag(1L)

        val order = inOrder(contentTagService, tagService)
        order.verify(contentTagService).deleteByTagId(tag.id)
        order.verify(tagService).delete(tag)
    }
}
