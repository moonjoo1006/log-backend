package com.theo.log.domain.exception

import org.springframework.http.HttpStatus

enum class ErrorCode(val status: HttpStatus, val message: String) {
    DUPLICATE_USER(HttpStatus.CONFLICT, "이미 가입된 유저입니다."),
    DUPLICATE_NICKNAME(HttpStatus.CONFLICT, "이미 사용 중인 닉네임입니다."),
    ALREADY_WITHDRAWN(HttpStatus.CONFLICT, "이미 탈퇴한 유저입니다."),
    DUPLICATE_CONTENT(HttpStatus.CONFLICT, "이미 등록된 책입니다."),
    INVALID_SCHEDULE_PERIOD(HttpStatus.BAD_REQUEST, "종료일은 시작일보다 뒤여야 합니다."),
    SCHEDULE_OVERLAPPED(HttpStatus.CONFLICT, "해당 기간에 이미 등록된 도서가 있습니다."),
    SCHEDULE_NOT_FOUND(HttpStatus.NOT_FOUND, "노출 기간이 지정되지 않은 콘텐츠입니다."),
    SCHEDULE_NOT_ENDED(HttpStatus.BAD_REQUEST, "노출 기간이 끝난 콘텐츠만 베스트 리뷰를 선정할 수 있습니다."),
    REQUIRED_TERMS_NOT_AGREED(HttpStatus.BAD_REQUEST, "필수 약관에 동의해야 합니다."),
    INVALID_TERMS_PERIOD(HttpStatus.BAD_REQUEST, "약관 종료일은 시작일보다 뒤여야 합니다."),
    REVIEW_ACCESS_DENIED(HttpStatus.FORBIDDEN, "본인의 리뷰만 삭제할 수 있습니다."),
    COMMENT_ACCESS_DENIED(HttpStatus.FORBIDDEN, "댓글 작성자 또는 리뷰 작성자만 삭제할 수 있습니다."),
    DUPLICATE_REPORT(HttpStatus.CONFLICT, "이미 신고한 대상입니다."),
    SELF_REPORT_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "본인 또는 본인이 작성한 글은 신고할 수 없습니다."),
    RESTORE_NOT_ALLOWED(HttpStatus.BAD_REQUEST, "리뷰만 복구할 수 있습니다."),
    INVALID_ADMIN_KEY(HttpStatus.UNAUTHORIZED, "어드민 키가 올바르지 않습니다."),
    ADMIN_UNAUTHORIZED(HttpStatus.UNAUTHORIZED, "어드민 로그인이 필요합니다."),
    DUPLICATE_TAG(HttpStatus.CONFLICT, "이미 등록된 태그입니다."),
    INVALID_CONTENT_QUESTION(HttpStatus.BAD_REQUEST, "추천 질문은 1~128자로 입력해야 합니다."),
}
