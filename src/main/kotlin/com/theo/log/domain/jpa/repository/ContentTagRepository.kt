package com.theo.log.domain.jpa.repository

import com.theo.log.domain.jpa.entity.ContentTag
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

@Repository
interface ContentTagRepository : JpaRepository<ContentTag, Long> {

    /** [contentId, Tag] 행. 책마다 붙인 순서(content_tag.id)대로 나온다. */
    @Query(
        "SELECT ct.contentId, t FROM ContentTag ct JOIN Tag t ON t.id = ct.tagId " +
            "WHERE ct.contentId IN :contentIds ORDER BY ct.id ASC"
    )
    fun findTagRowsByContentIds(@Param("contentIds") contentIds: Collection<Long>): List<Array<Any>>

    /** [tagId, 붙은 책 수] 행. */
    @Query("SELECT ct.tagId, COUNT(ct) FROM ContentTag ct GROUP BY ct.tagId")
    fun countGroupByTagId(): List<Array<Any>>

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM ContentTag ct WHERE ct.contentId = :contentId")
    fun deleteByContentId(@Param("contentId") contentId: Long)

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM ContentTag ct WHERE ct.tagId = :tagId")
    fun deleteByTagId(@Param("tagId") tagId: Long)
}
