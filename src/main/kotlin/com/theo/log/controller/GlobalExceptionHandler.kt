package com.theo.log.controller

import com.theo.log.domain.exception.RequiredTermsNotAgreedException
import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(NoSuchElementException::class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    fun handleNotFound(e: NoSuchElementException): Map<String, String?> =
        mapOf("message" to e.message)

    @ExceptionHandler(RequiredTermsNotAgreedException::class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    fun handleRequiredTermsNotAgreed(e: RequiredTermsNotAgreedException): Map<String, String?> =
        mapOf("message" to e.message)
}
