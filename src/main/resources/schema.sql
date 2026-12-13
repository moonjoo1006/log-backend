CREATE DATABASE IF NOT EXISTS log
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;
USE log;

CREATE TABLE IF NOT EXISTS users
(
    id                BIGINT      NOT NULL AUTO_INCREMENT,
    app_user_id       BIGINT      NOT NULL,
    nickname          VARCHAR(32) NOT NULL,
    status            VARCHAR(16) NOT NULL,
    email             VARCHAR(32),
    profile_image_url VARCHAR(512),
    created_at        DATETIME(6) NOT NULL,
    updated_at        DATETIME(6) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS content
(
    id              BIGINT       NOT NULL AUTO_INCREMENT,
    category_type   VARCHAR(20)  NOT NULL,
    title           VARCHAR(255) NOT NULL,
    description     TEXT,
    cover_image_url VARCHAR(500),
    purchase_url    VARCHAR(500),
    author          VARCHAR(255),
    publisher       VARCHAR(255),
    isbn            VARCHAR(20),
    director        VARCHAR(255),
    runtime_minutes INT,
    created_at      DATETIME(6)  NOT NULL,
    updated_at      DATETIME(6)  NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS schedule
(
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    content_id BIGINT      NOT NULL,
    started_at DATETIME(6) NOT NULL,
    ended_at   DATETIME(6) NOT NULL,
    status     VARCHAR(10) NOT NULL,
    memo       VARCHAR(200),
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS review
(
    id            BIGINT      NOT NULL AUTO_INCREMENT,
    user_id       BIGINT      NOT NULL,
    content_id    BIGINT      NOT NULL,
    comment       TEXT,
    short_comment VARCHAR(512),
    rating        TINYINT,
    visible       TINYINT(1)  NOT NULL DEFAULT 1,
    status        VARCHAR(16) NOT NULL DEFAULT 'PUBLISHED',
    is_best       TINYINT(1)  NOT NULL DEFAULT 0,
    created_at    DATETIME(6) NOT NULL,
    updated_at    DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_review_user_status (user_id, status),
    KEY idx_review_content_status (content_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS review_question
(
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    review_id  BIGINT       NOT NULL,
    question   VARCHAR(128) NOT NULL,
    sequence   INT          NOT NULL DEFAULT 0,
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    KEY idx_review_question_review (review_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 책마다 리뷰 작성 화면에 보여줄 추천 질문 (어드민 관리). 답변은 review_question/review_answer 에 문장째 복사된다.
CREATE TABLE IF NOT EXISTS content_question
(
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    content_id BIGINT       NOT NULL,
    question   VARCHAR(128) NOT NULL,
    sequence   INT          NOT NULL DEFAULT 0,
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    KEY idx_content_question_content (content_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS tag
(
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    name       VARCHAR(32) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_tag_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- 책에 붙은 태그. 책의 태그는 통째로 지우고 다시 저장하므로 id 순서가 노출 순서다
CREATE TABLE IF NOT EXISTS content_tag
(
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    content_id BIGINT      NOT NULL,
    tag_id     BIGINT      NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_content_tag (content_id, tag_id),
    -- 태그로 책 찾기(필터·검색)와 태그 삭제용
    KEY idx_content_tag_tag (tag_id, content_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS review_answer
(
    id                 BIGINT      NOT NULL AUTO_INCREMENT,
    review_id          BIGINT      NOT NULL,
    review_question_id BIGINT      NOT NULL,
    answer             TEXT        NOT NULL,
    created_at         DATETIME(6) NOT NULL,
    updated_at         DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_review_answer_review (review_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS review_quote
(
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    review_id  BIGINT      NOT NULL,
    quote      TEXT        NOT NULL,
    reason     TEXT        NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_review_quote_review (review_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS content_like
(
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    user_id    BIGINT      NOT NULL,
    content_id BIGINT      NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS terms
(
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    title      VARCHAR(128) NOT NULL,               -- 약관 제목 (예: 개인정보 처리방침)
    url        VARCHAR(512) NULL,               -- 약관 전문 링크 (전문이 없는 약관은 NULL)
    required   TINYINT(1)   NOT NULL,
    started_at DATETIME(6)  NOT NULL,
    ended_at   DATETIME(6)  NOT NULL,
    sequence   INT          NOT NULL DEFAULT 0,
    status     VARCHAR(16)  NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(6)  NOT NULL,
    updated_at DATETIME(6)  NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS terms_agreement
(
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    user_id    BIGINT      NOT NULL,
    terms_id   BIGINT      NOT NULL,
    agreed     TINYINT(1)  NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS review_comment
(
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    review_id  BIGINT      NOT NULL,
    user_id    BIGINT      NOT NULL,
    content    TEXT        NOT NULL,
    status     VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_review_comment_review_status (review_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS review_comment_like
(
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    user_id    BIGINT      NOT NULL,
    comment_id BIGINT      NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_review_comment_like (user_id, comment_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS review_like
(
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    user_id    BIGINT      NOT NULL,
    review_id  BIGINT      NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_review_like (user_id, review_id),
    -- uq_review_like는 선두가 user_id라 review_id 단독 집계(좋아요 수)에서 못 탄다
    KEY idx_review_like_review (review_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS report
(
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    reporter_id  BIGINT       NOT NULL,
    target_type  VARCHAR(16)  NOT NULL,
    target_id    BIGINT       NOT NULL,
    target_owner_id BIGINT    NULL,               -- 신고 대상 작성자 (대상 삭제 후에도 추적)
    target_snapshot TEXT      NULL,               -- 접수 시점 대상 원문 (삭제 후 판정 근거)
    reason       VARCHAR(32)  NOT NULL,
    status       VARCHAR(16)  NOT NULL DEFAULT 'PENDING',
    processed_by BIGINT       NULL,
    processed_at DATETIME(6)  NULL,
    process_memo VARCHAR(500) NULL,
    created_at   DATETIME(6)  NOT NULL,
    updated_at   DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_report_reporter_target (reporter_id, target_type, target_id),
    -- uq_report_reporter_target은 선두가 reporter_id라 대상 기준 조회에서 못 탄다
    KEY idx_report_target (target_type, target_id),
    KEY idx_report_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;