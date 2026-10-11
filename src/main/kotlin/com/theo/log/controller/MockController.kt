package com.theo.log.controller

import com.theo.log.domain.common.*
import com.theo.log.domain.jpa.entity.*
import com.theo.log.domain.jpa.repository.*
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.context.annotation.Profile
import org.springframework.http.HttpStatus
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDateTime

@Tag(name = "Mock", description = "Mock 데이터 API")
@Profile("!production")
@RestController
@RequestMapping("/mock")
class MockController(
    private val userRepository: UserRepository,
    private val contentRepository: ContentRepository,
    private val contentQuestionRepository: ContentQuestionRepository,
    private val scheduleRepository: ScheduleRepository,
    private val reviewRepository: ReviewRepository,
    private val reviewQuestionRepository: ReviewQuestionRepository,
    private val reviewAnswerRepository: ReviewAnswerRepository,
    private val reviewQuoteRepository: ReviewQuoteRepository,
    private val reviewCommentRepository: ReviewCommentRepository,
    private val reviewCommentLikeRepository: ReviewCommentLikeRepository,
    private val contentLikeRepository: ContentLikeRepository,
    private val termsRepository: TermsRepository,
    private val termsAgreementRepository: TermsAgreementRepository,
) {

    @Operation(summary = "Mock 데이터 초기화", description = "data.sql의 전체 데이터를 생성합니다.")
    @PostMapping("/init")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    fun init(): Map<String, String> {
        val users = userRepository.saveAll(
            listOf(
                User(appUserId = 1001, nickname = "테오",  status = UserStatus.JOIN,     email = "theo@example.com",   profileImageUrl = "https://example.com/profile/theo.jpg"),
                User(appUserId = 1002, nickname = "라라",  status = UserStatus.JOIN,     email = "lara@example.com",   profileImageUrl = "https://example.com/profile/lara.jpg"),
                User(appUserId = 1003, nickname = "민준",  status = UserStatus.WITHDRAW, email = "minjun@example.com", profileImageUrl = null),
            )
        )

        val contents = contentRepository.saveAll(
            listOf(
                Content(categoryType = CategoryType.BOOK, title = "사피엔스",           description = "인류의 역사를 새로운 시각으로 조명한 책",            coverImageUrl = "https://image.yes24.com/goods/257435/XL", author = "유발 하라리",       publisher = "김영사",   isbn = "9788934972464"),
                Content(categoryType = CategoryType.BOOK, title = "아몬드",             description = "감정을 느끼지 못하는 소년의 성장 이야기",            coverImageUrl = "https://image.yes24.com/goods/257435/XL", author = "손원평",           publisher = "창비",     isbn = "9788936434588"),
                Content(categoryType = CategoryType.BOOK, title = "채식주의자",         description = "한 여성의 채식 선언으로 시작되는 이야기",            coverImageUrl = "https://image.yes24.com/goods/257435/XL", author = "한강",             publisher = "창비",     isbn = "9788936434519"),
                Content(categoryType = CategoryType.BOOK, title = "82년생 김지영",      description = "한 여성의 평범한 일상을 통해 바라본 사회 구조",      coverImageUrl = "https://image.yes24.com/goods/257435/XL", author = "조남주",           publisher = "민음사",   isbn = "9788937473135"),
                Content(categoryType = CategoryType.BOOK, title = "소년이 온다",        description = "1980년 5월 광주의 이야기",                           coverImageUrl = "https://image.yes24.com/goods/257435/XL", author = "한강",             publisher = "창비",     isbn = "9788936434632"),
                Content(categoryType = CategoryType.BOOK, title = "데미안",             description = "자신을 찾아가는 한 소년의 내면 성장 이야기",         coverImageUrl = "https://image.yes24.com/goods/257435/XL", author = "헤르만 헤세",      publisher = "민음사",   isbn = "9788937460449"),
                Content(categoryType = CategoryType.BOOK, title = "어린 왕자",          description = "사막에 불시착한 조종사와 어린 왕자의 만남",          coverImageUrl = "https://image.yes24.com/goods/257435/XL", author = "생텍쥐페리",       publisher = "민음사",   isbn = "9788937460203"),
                Content(categoryType = CategoryType.BOOK, title = "나미야 잡화점의 기적", description = "낡은 잡화점 우편함을 통해 이어지는 인연들",        coverImageUrl = "https://image.yes24.com/goods/257435/XL", author = "히가시노 게이고",  publisher = "현대문학", isbn = "9788972756128"),
                Content(categoryType = CategoryType.BOOK, title = "죄와 벌",            description = "살인을 저지른 청년의 죄책감과 구원의 이야기",        coverImageUrl = "https://image.yes24.com/goods/257435/XL", author = "도스토옙스키",     publisher = "민음사",   isbn = "9788937460067"),
                Content(categoryType = CategoryType.BOOK, title = "총균쇠",             description = "문명의 불평등한 발전을 탐구한 역작",                 coverImageUrl = "https://image.yes24.com/goods/257435/XL", author = "재레드 다이아몬드", publisher = "김영사",  isbn = "9788934970064"),
            )
        )

        scheduleRepository.saveAll(
            listOf(
                Schedule(content = contents[0], startedAt = LocalDateTime.of(2026, 3, 1, 0, 0, 0),  endedAt = LocalDateTime.of(2026, 3, 31, 23, 59, 59), status = ScheduleStatus.ON,  memo = "3월 필독서"),
                Schedule(content = contents[1], startedAt = LocalDateTime.of(2026, 4, 1, 0, 0, 0),  endedAt = LocalDateTime.of(2026, 4, 30, 23, 59, 59), status = ScheduleStatus.ON,  memo = "4월 필독서"),
                Schedule(content = contents[2], startedAt = LocalDateTime.of(2026, 2, 1, 0, 0, 0),  endedAt = LocalDateTime.of(2026, 2, 28, 23, 59, 59), status = ScheduleStatus.OFF, memo = "2월 완료"),
            )
        )

        val reviews = reviewRepository.saveAll(
            listOf(
                Review(user = users[0], content = contents[0], comment = "인류의 역사를 이렇게 쉽고 흥미롭게 풀어낼 수 있다니 놀랍다. 강력 추천.", shortComment = "역사를 보는 눈이 달라졌다",        rating = 5, visible = true,  status = ReviewStatus.PUBLISHED),
                Review(user = users[1], content = contents[0], comment = "방대한 내용이지만 술술 읽힌다. 다만 후반부가 조금 아쉬웠다.",              shortComment = "흥미롭지만 후반부는 다소 아쉬움", rating = 4, visible = true,  status = ReviewStatus.PUBLISHED),
                Review(user = users[0], content = contents[1], comment = "감정이 없는 주인공의 시선으로 세상을 바라보는 경험이 신선했다.",           shortComment = "조용하지만 묵직한 울림",          rating = 5, visible = true,  status = ReviewStatus.PUBLISHED),
                Review(user = users[1], content = contents[2], comment = "한강 작가 특유의 문체가 인상적이었다. 읽는 내내 불편하지만 멈출 수 없었다.", shortComment = "불편하지만 강렬한 작품",          rating = 4, visible = false, status = ReviewStatus.PUBLISHED),
                Review(user = users[0], content = contents[3], comment = "김지영의 이야기가 남의 이야기 같지 않았다. 주변에서 흔히 볼 수 있는 일들이라 더 씁쓸했다.", shortComment = "공감되지만 씁쓸한 책",      rating = 4, visible = true,  status = ReviewStatus.DRAFT),
                Review(user = users[1], content = contents[4], comment = "읽는 내내 마음이 무거웠다. 역사의 아픔을 이렇게 섬세하게 담아낼 수 있다는 게 놀랍다.",    shortComment = "무겁고 아프지만 꼭 읽어야 할 책", rating = 5, visible = true,  status = ReviewStatus.DRAFT),
                Review(user = users[0], content = contents[5], comment = "어릴 때 읽었을 때와는 전혀 다르게 다가왔다. 자아를 찾는 과정이 지금의 나와 겹쳤다.",      shortComment = "다시 읽길 잘했다",               rating = 5, visible = true,  status = ReviewStatus.DRAFT),
                Review(user = users[1], content = contents[6], comment = "단순한 동화인 줄 알았는데 읽을수록 깊은 의미가 숨어 있었다. 어른을 위한 동화.",           shortComment = "어른이 읽어야 할 동화",           rating = 4, visible = true,  status = ReviewStatus.DRAFT),
            )
        )

        val questions = reviewQuestionRepository.saveAll(
            listOf(
                ReviewQuestion(reviewId = reviews[0].id, question = "이 책에서 가장 인상 깊었던 부분은?", sequence = 0),
                ReviewQuestion(reviewId = reviews[0].id, question = "다음에 읽고 싶은 책이 생겼나요?",    sequence = 1),
                ReviewQuestion(reviewId = reviews[2].id, question = "주인공에게 공감했던 순간은?",        sequence = 0),
            )
        )

        reviewAnswerRepository.saveAll(
            listOf(
                ReviewAnswer(reviewId = reviews[0].id, reviewQuestionId = questions[0].id, answer = "인지혁명 파트에서 언어가 인류를 어떻게 변화시켰는지 설명하는 부분이 특히 좋았다."),
                ReviewAnswer(reviewId = reviews[0].id, reviewQuestionId = questions[1].id, answer = "총균쇠를 바로 구매했다."),
                ReviewAnswer(reviewId = reviews[2].id, reviewQuestionId = questions[2].id, answer = "감정을 표현하지 못해 오해받는 장면에서 많이 공감했다."),
            )
        )

        reviewQuoteRepository.saveAll(
            listOf(
                ReviewQuote(reviewId = reviews[0].id, quote = "역사는 승자의 것이 아니라 이야기하는 자의 것이다.",    reason = "관점에 따라 역사가 달라진다는 점이 인상 깊었다."),
                ReviewQuote(reviewId = reviews[2].id, quote = "나는 괜찮다고 말했지만, 아무도 믿지 않았다.",          reason = "겉과 속이 다른 마음을 잘 표현했다."),
                ReviewQuote(reviewId = reviews[2].id, quote = "감정이 없다는 건, 아무것도 느끼지 못한다는 게 아니었다.", reason = "무감정에 대한 통찰이 새로웠다."),
            )
        )

        contentLikeRepository.saveAll(
            listOf(
                ContentLike(userId = users[0].id, contentId = contents[0].id),
                ContentLike(userId = users[0].id, contentId = contents[1].id),
                ContentLike(userId = users[0].id, contentId = contents[2].id),
            )
        )

        val terms = termsRepository.saveAll(
            listOf(
                Terms(type = TermsType.AGE,     version = 1, content = "만 14세 이상 회원만 가입할 수 있습니다.",  required = true, startedAt = LocalDateTime.of(2026, 1, 1, 0, 0, 0), endedAt = LocalDateTime.of(2099, 12, 31, 23, 59, 59), sequence = 0, status = TermsStatus.ACTIVE),
                Terms(type = TermsType.PRIVACY, version = 1, content = "개인정보 수집 및 이용에 동의합니다.",       required = true, startedAt = LocalDateTime.of(2026, 1, 1, 0, 0, 0), endedAt = LocalDateTime.of(2099, 12, 31, 23, 59, 59), sequence = 1, status = TermsStatus.ACTIVE),
                Terms(type = TermsType.SERVICE, version = 1, content = "서비스 이용약관에 동의합니다.",             required = true, startedAt = LocalDateTime.of(2026, 1, 1, 0, 0, 0), endedAt = LocalDateTime.of(2099, 12, 31, 23, 59, 59), sequence = 2, status = TermsStatus.ACTIVE),
            )
        )

        termsAgreementRepository.saveAll(
            listOf(
                TermsAgreement(userId = users[0].id, termsId = terms[0].id, agreed = true),
                TermsAgreement(userId = users[0].id, termsId = terms[1].id, agreed = true),
                TermsAgreement(userId = users[0].id, termsId = terms[2].id, agreed = true),
            )
        )

        return mapOf("message" to "Mock 데이터가 성공적으로 생성되었습니다.")
    }

    @Operation(summary = "Mock 스케줄 추가 생성", description = "/mock/init 이후 나머지 컨텐츠(4~10번)에 대한 스케줄을 추가로 생성합니다.")
    @PostMapping("/schedules")
    @ResponseStatus(HttpStatus.CREATED)
    fun createSchedules(): Map<String, Any> {
        val contents = contentRepository.findAll()
        check(contents.size >= 10) { "컨텐츠가 부족합니다. /mock/init 을 먼저 호출해주세요." }

        val created = scheduleRepository.saveAll(
            listOf(
                Schedule(content = contents[3], startedAt = LocalDateTime.of(2026, 5,  1, 0, 0, 0),  endedAt = LocalDateTime.of(2026, 5, 31, 23, 59, 59), status = ScheduleStatus.ON,  memo = "5월 필독서"),
                Schedule(content = contents[4], startedAt = LocalDateTime.of(2026, 6,  1, 0, 0, 0),  endedAt = LocalDateTime.of(2026, 6, 30, 23, 59, 59), status = ScheduleStatus.ON,  memo = "6월 필독서"),
                Schedule(content = contents[5], startedAt = LocalDateTime.of(2025, 12, 1, 0, 0, 0),  endedAt = LocalDateTime.of(2025, 12, 31, 23, 59, 59), status = ScheduleStatus.OFF, memo = "12월 완료"),
                Schedule(content = contents[6], startedAt = LocalDateTime.of(2026, 1,  1, 0, 0, 0),  endedAt = LocalDateTime.of(2026, 1, 31, 23, 59, 59), status = ScheduleStatus.OFF, memo = "1월 완료"),
                Schedule(content = contents[7], startedAt = LocalDateTime.of(2025, 10, 1, 0, 0, 0),  endedAt = LocalDateTime.of(2025, 10, 31, 23, 59, 59), status = ScheduleStatus.OFF, memo = "10월 완료"),
                Schedule(content = contents[8], startedAt = LocalDateTime.of(2025, 11, 1, 0, 0, 0),  endedAt = LocalDateTime.of(2025, 11, 30, 23, 59, 59), status = ScheduleStatus.OFF, memo = "11월 완료"),
                Schedule(content = contents[9], startedAt = LocalDateTime.of(2026, 7,  1, 0, 0, 0),  endedAt = LocalDateTime.of(2026, 7, 31, 23, 59, 59), status = ScheduleStatus.ON,  memo = "7월 필독서"),
            )
        )

        return mapOf("message" to "스케줄 Mock 데이터가 생성되었습니다.", "count" to created.size)
    }

    @Operation(summary = "Mock 데이터 전체 삭제", description = "모든 테이블의 데이터를 삭제합니다.")
    @PostMapping("/clear")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    fun clear() {
        termsAgreementRepository.deleteAll()
        termsRepository.deleteAll()
        contentLikeRepository.deleteAll()
        reviewCommentLikeRepository.deleteAll()
        reviewCommentRepository.deleteAll()
        reviewAnswerRepository.deleteAll()
        reviewQuoteRepository.deleteAll()
        reviewQuestionRepository.deleteAll()
        reviewRepository.deleteAll()
        scheduleRepository.deleteAll()
        contentQuestionRepository.deleteAll()
        contentRepository.deleteAll()
        userRepository.deleteAll()
    }
}