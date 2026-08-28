package com.theo.log.controller.request

import com.theo.log.domain.common.ReportReason

data class ReportCreateRequest(
    val reason: ReportReason,
)
