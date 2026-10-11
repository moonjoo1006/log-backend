package com.theo.log.domain.jpa.service

import com.theo.log.domain.jpa.entity.ContentQuestion
import com.theo.log.domain.jpa.repository.ContentQuestionRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class ContentQuestionService(val contentQuestionRepository: ContentQuestionRepository) {

    @Transactional(readOnly = true)
    fun findByContentId(contentId: Long): List<ContentQuestion> {
        return contentQuestionRepository.findByContentIdOrderBySequenceAsc(contentId)
    }

    /** 그 책의 추천 질문을 통째로 바꾼다. 목록 순서가 곧 노출 순서다. */
    @Transactional
    fun replaceForContent(contentId: Long, questions: List<String>): List<ContentQuestion> {
        contentQuestionRepository.deleteByContentId(contentId)
        if (questions.isEmpty()) return emptyList()
        return contentQuestionRepository.saveAll(
            questions.mapIndexed { idx, question ->
                ContentQuestion(contentId = contentId, question = question, sequence = idx)
            }
        )
    }
}
