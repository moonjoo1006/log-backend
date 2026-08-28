package com.theo.log.domain.common

enum class ReportReason(val desc: String) {
    ABUSE("욕설·비방"),
    SPAM("스팸·광고"),
    SEXUAL("음란물"),
    FLOOD("도배"),
    PRIVACY("개인정보 노출"),
    ETC("기타"),
}
