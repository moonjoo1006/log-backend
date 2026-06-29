package com.theo.log.infra.kakao

import com.fasterxml.jackson.annotation.JsonProperty

/**
 * Kakao 책 검색 API 응답.
 * https://developers.kakao.com/docs/ko/daum-search/dev-guide#search-book
 */
data class KakaoBookSearchResponse(
    val documents: List<KakaoBookDocument> = emptyList(),
    val meta: KakaoBookMeta = KakaoBookMeta(),
)

data class KakaoBookMeta(
    @JsonProperty("total_count") val totalCount: Int = 0,
    @JsonProperty("pageable_count") val pageableCount: Int = 0,
    @JsonProperty("is_end") val isEnd: Boolean = true,
)

data class KakaoBookDocument(
    val title: String = "",
    val contents: String = "",
    val url: String = "",
    // "ISBN10 ISBN13" 형태로 공백 구분될 수 있음
    val isbn: String = "",
    val datetime: String = "",
    val authors: List<String> = emptyList(),
    val publisher: String = "",
    val translators: List<String> = emptyList(),
    val price: Int = 0,
    @JsonProperty("sale_price") val salePrice: Int = 0,
    val thumbnail: String = "",
    val status: String = "",
)
