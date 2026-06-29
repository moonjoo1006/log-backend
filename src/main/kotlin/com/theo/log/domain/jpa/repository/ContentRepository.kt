package com.theo.log.domain.jpa.repository

import com.theo.log.domain.common.CategoryType
import com.theo.log.domain.jpa.entity.Content
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

@Repository
interface ContentRepository : JpaRepository<Content, Long> {

    @Query(
        """
        SELECT c FROM Content c
        WHERE (:category IS NULL OR c.categoryType = :category)
          AND (:keyword IS NULL OR c.title LIKE CONCAT('%', :keyword, '%'))
        """
    )
    fun findContents(
        @Param("category") category: CategoryType?,
        @Param("keyword") keyword: String?,
        pageable: Pageable,
    ): Page<Content>
}
