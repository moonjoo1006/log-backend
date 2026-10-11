package com.theo.log.domain.jpa.entity

import com.theo.log.domain.common.BaseTimeEntity
import jakarta.persistence.*

/** 책마다 리뷰 작성 화면에 보여줄 추천 질문. 사용자가 답한 질문은 review_question 에 문장째 복사되므로 여기를 고쳐도 기존 리뷰는 바뀌지 않는다. */
@Entity
@Table(
    name = "content_question",
    indexes = [Index(name = "idx_content_question_content", columnList = "content_id")],
)
class ContentQuestion(
    val contentId: Long,

    @Column(nullable = false, length = 128)
    val question: String,

    @Column(nullable = false)
    val sequence: Int = 0,
) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0
}
