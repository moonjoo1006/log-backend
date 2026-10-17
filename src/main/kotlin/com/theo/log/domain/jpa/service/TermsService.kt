package com.theo.log.domain.jpa.service

import com.theo.log.domain.jpa.entity.Terms
import com.theo.log.domain.jpa.repository.TermsRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

@Service
class TermsService(val termsRepository: TermsRepository) {

    @Transactional(readOnly = true)
    fun findActiveTerms(): List<Terms> {
        return termsRepository.findActiveTerms(now = LocalDateTime.now())
    }

    @Transactional(readOnly = true)
    fun findAll(): List<Terms> {
        return termsRepository.findAllByOrderByIdDesc()
    }

    @Transactional(readOnly = true)
    fun getById(id: Long): Terms {
        return termsRepository.findById(id).orElseThrow { NoSuchElementException("존재하지 않는 약관입니다.") }
    }

    @Transactional
    fun create(terms: Terms): Terms {
        return termsRepository.save(terms)
    }
}
