package com.theo.log.domain.jpa.service

import com.theo.log.domain.jpa.entity.ContentTag
import com.theo.log.domain.jpa.entity.Tag
import com.theo.log.domain.jpa.repository.ContentTagRepository
import org.junit.jupiter.api.Test
import org.mockito.ArgumentCaptor
import org.mockito.BDDMockito.given
import org.mockito.Mockito
import org.mockito.Mockito.inOrder
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ContentTagServiceTest {

    private val contentTagRepository = mock(ContentTagRepository::class.java)
    private val contentTagService = ContentTagService(contentTagRepository)

    @Test
    fun `책 ID 별로 태그를 쿼리 순서대로 묶는다`() {
        val novel = Tag(name = "소설")
        val essay = Tag(name = "에세이")
        given(contentTagRepository.findTagRowsByContentIds(listOf(1L, 2L))).willReturn(
            listOf(arrayOf<Any>(1L, essay), arrayOf<Any>(2L, novel), arrayOf<Any>(1L, novel))
        )

        val result = contentTagService.findTagsByContentIds(listOf(1L, 2L))

        assertEquals(listOf("에세이", "소설"), result[1L]?.map { it.name })
        assertEquals(listOf("소설"), result[2L]?.map { it.name })
    }

    @Test
    fun `책 ID 목록이 비어 있으면 쿼리하지 않는다`() {
        assertTrue(contentTagService.findTagsByContentIds(emptyList()).isEmpty())

        verifyNoInteractions(contentTagRepository)
    }

    @Test
    fun `책 태그를 바꾸면 기존 연결을 지우고 보낸 순서대로 저장한다`() {
        contentTagService.replaceForContent(1L, listOf(7L, 3L))

        @Suppress("UNCHECKED_CAST")
        val captor = ArgumentCaptor.forClass(List::class.java) as ArgumentCaptor<List<ContentTag>>
        val order = inOrder(contentTagRepository)
        order.verify(contentTagRepository).deleteByContentId(1L)
        order.verify(contentTagRepository).saveAll(captor.capture() ?: emptyList())
        assertEquals(listOf(7L, 3L), captor.value.map { it.tagId })
    }

    @Test
    fun `빈 목록으로 바꾸면 기존 연결만 지운다`() {
        contentTagService.replaceForContent(1L, emptyList())

        verify(contentTagRepository).deleteByContentId(1L)
        verify(contentTagRepository, never()).saveAll(Mockito.anyList<ContentTag>())
    }
}
