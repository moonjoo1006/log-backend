package com.theo.log.controller.request

/** 구매 링크 수정. null 이면 링크를 지운다. */
data class PurchaseUrlUpdateRequest(
    val purchaseUrl: String? = null,
)
