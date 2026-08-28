package com.theo.log.controller.request

data class ReportProcessRequest(
    /** 판단 근거. 마지막 판정만 남으므로 번복하면 덮어써진다. */
    val memo: String? = null,
)
