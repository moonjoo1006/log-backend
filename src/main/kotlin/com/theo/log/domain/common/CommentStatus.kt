package com.theo.log.domain.common

enum class CommentStatus(val desc: String) {
    ACTIVE("활성"),
    DELETED("삭제"),
    HIDDEN("리뷰 작성자가 가림"),
    BLOCKED("신고 승인으로 가림"),
}