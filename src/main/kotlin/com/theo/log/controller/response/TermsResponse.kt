package com.theo.log.controller.response

data class TermsResponse(
    val id: Long,
    val title: String,
    val url: String?,
    val required: Boolean,
    val sequence: Int,
)