package com.theo.log.domain.jpa.repository

import com.theo.log.domain.jpa.entity.ContentQuestion
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

@Repository
interface ContentQuestionRepository : JpaRepository<ContentQuestion, Long> {

    fun findByContentIdOrderBySequenceAsc(contentId: Long): List<ContentQuestion>

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM ContentQuestion q WHERE q.contentId = :contentId")
    fun deleteByContentId(@Param("contentId") contentId: Long)
}
