package com.theo.log.infra.kakao

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient

@Component
class KakaoBookClient(
    builder: RestClient.Builder,
    @Value("\${kakao.rest-api-key:}") private val restApiKey: String,
) {
    // Boot가 구성한 RestClient.Builder를 주입받아 Kotlin Jackson 모듈/컨버터를 그대로 사용한다.
    private val restClient = builder
        .baseUrl(BASE_URL)
        .defaultHeader("Authorization", "KakaoAK $restApiKey")
        .build()

    fun searchBooks(query: String, page: Int, size: Int, sort: String?, target: String?): KakaoBookSearchResponse {
        return restClient.get()
            .uri { builder ->
                builder.path("/v3/search/book")
                    .queryParam("query", query)
                    .queryParam("page", page)
                    .queryParam("size", size)
                    .apply {
                        sort?.let { queryParam("sort", it) }
                        target?.let { queryParam("target", it) }
                    }
                    .build()
            }
            .retrieve()
            .body(KakaoBookSearchResponse::class.java)
            ?: KakaoBookSearchResponse()
    }

    companion object {
        private const val BASE_URL = "https://dapi.kakao.com"
    }
}
