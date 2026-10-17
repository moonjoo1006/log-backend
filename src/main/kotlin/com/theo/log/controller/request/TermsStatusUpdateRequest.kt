package com.theo.log.controller.request

import com.theo.log.domain.common.TermsStatus

/** 사용(ACTIVE) / 사용안함(INACTIVE). */
data class TermsStatusUpdateRequest(
    val status: TermsStatus,
)
