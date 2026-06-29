package com.theo.log.application

import com.theo.log.controller.response.BookItem
import com.theo.log.controller.response.BookSearchResponse
import com.theo.log.infra.kakao.KakaoBookClient
import com.theo.log.infra.kakao.KakaoBookDocument
import org.springframework.stereotype.Service

@Service
class BookSearchApplication(
    private val kakaoBookClient: KakaoBookClient,
) {

    fun searchBooks(query: String, page: Int, size: Int, sort: String?): BookSearchResponse {
        val response = kakaoBookClient.searchBooks(query, page, size, sort, target = null)
        return BookSearchResponse(
            books = response.documents.map { it.toBookItem() },
            page = page,
            isEnd = response.meta.isEnd,
            totalCount = response.meta.totalCount,
            pageableCount = response.meta.pageableCount,
        )
    }

    private fun KakaoBookDocument.toBookItem() = BookItem(
        title = title,
        authors = authors,
        translators = translators,
        publisher = publisher,
        isbn = parseIsbn(isbn),
        thumbnail = thumbnail,
        contents = contents,
        url = url,
        datetime = datetime,
        price = price,
        salePrice = salePrice,
        status = status,
    )

    // Kakao isbn은 "ISBN10 ISBN13" 형태로 공백 구분될 수 있다. 13자리를 우선 사용한다.
    private fun parseIsbn(raw: String): String {
        val tokens = raw.trim().split(" ").filter { it.isNotBlank() }
        return tokens.firstOrNull { it.length == 13 } ?: tokens.firstOrNull() ?: ""
    }
}
