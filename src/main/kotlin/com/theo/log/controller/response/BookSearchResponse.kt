package com.theo.log.controller.response

data class BookSearchResponse(
    val books: List<BookItem>,
    val page: Int,
    val isEnd: Boolean,
    val totalCount: Int,
    val pageableCount: Int,
)

data class BookItem(
    val title: String,
    val authors: List<String>,
    val translators: List<String>,
    val publisher: String,
    val isbn: String,
    val thumbnail: String,
    val contents: String,
    val url: String,
    val datetime: String,
    val price: Int,
    val salePrice: Int,
    val status: String,
)
