# 신고(Report) 테이블 설계

> **한 줄 요약**: 리뷰 신고와 댓글 신고를 `report` 테이블 **하나**로 관리하기 위한 설계.
>
> **상태**: 구현 완료(entity·repository·service·DDL·문서) · 작성일 2026-07-30 · 구현일 2026-07-31
> **이번 범위**: entity → repository → service (`docs/backend-convention.md` 기준). 신고 API·어드민 처리 API는 다음 단계(§6).

---

## 1. 배경

현재 코드베이스에 신고 관련 테이블·엔티티·API가 전혀 없다 (`grep -riE "report|신고"` → 0건).
리뷰와 댓글 두 대상을 신고할 수 있어야 하고, **테이블은 하나로** 관리하기로 했다.

## 2. 확정된 결정과 근거

나중에 같은 논의를 반복하지 않도록 "왜 그렇게 정했는지"를 함께 남긴다.

### 2-1. 대상 참조 → `target_type` + `target_id` (다형 참조)

| 선택지 | 판단 |
|---|---|
| **`target_type` + `target_id`** ✅ | 컬럼 2개로 리뷰·댓글 모두 수용. 나중에 콘텐츠·유저 신고가 생겨도 **enum 값만 추가**하면 끝 |
| `review_id` / `comment_id` 둘 다 nullable | DB FK를 걸 수 있어 무결성은 강하지만, 신고 대상이 늘 때마다 컬럼 + 인덱스 + CHECK 제약이 계속 증가 |

**대가**: DB FK를 걸 수 없다 → 존재하지 않는 `target_id`를 DB가 막지 못한다.
application 레이어에서 대상 존재를 검증해야 한다 (아래 §6-2).

이 프로젝트는 이미 `review_like`·`review_comment`·`review_quote` 등이 `Long` 소프트 참조를 쓰고 있어
(어드민 문서 ERD의 **점선 관계**) 컨벤션과도 맞는다.

### 2-2. 신고 사유 → enum만

자유 텍스트 `detail` 컬럼은 두지 않는다. 사유별 집계·필터링이 어드민 운영에 필요하고,
텍스트가 섞이면 그게 불가능해진다.

### 2-3. 처리 기록 → `report` 컬럼으로 (별도 이력 테이블 없음)

`status`, `processed_by`, `processed_at`, `process_memo`를 `report` 행에 둔다.

별도 `report_history` 테이블은 상태가 여러 번 오가는 워크플로우
(*반려 → 이의제기 → 재검토 → 승인*)에서만 값을 한다. 신고는 보통
**PENDING → ACCEPTED/REJECTED 한 번으로 끝나므로** 과하다.

**대가**: 마지막 판정만 남는다. 판정을 번복하면 이전 기록은 덮어써진다.

### 2-4. 중복 신고 → `UNIQUE (reporter_id, target_type, target_id)`

1인 1대상 1신고. 같은 사람이 같은 대상을 반복 신고해 통계를 부풀리는 것을 DB 레벨에서 막는다.

---

## 3. 테이블 스키마

```sql
CREATE TABLE IF NOT EXISTS report
(
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    reporter_id   BIGINT       NOT NULL,               -- users.id (소프트 참조)
    target_type   VARCHAR(16)  NOT NULL,               -- ReportTargetType
    target_id     BIGINT       NOT NULL,               -- review.id | review_comment.id
    reason        VARCHAR(32)  NOT NULL,               -- ReportReason
    status        VARCHAR(16)  NOT NULL DEFAULT 'PENDING',  -- ReportStatus
    processed_by  BIGINT       NULL,                   -- 처리한 운영자 users.id
    processed_at  DATETIME(6)  NULL,
    process_memo  VARCHAR(500) NULL,                   -- 판단 근거
    created_at    DATETIME(6)  NOT NULL,
    updated_at    DATETIME(6)  NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_report_reporter_target (reporter_id, target_type, target_id),
    KEY idx_report_target (target_type, target_id),   -- 특정 리뷰/댓글의 신고 조회·집계
    KEY idx_report_status (status)                    -- 어드민 미처리(PENDING) 목록
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
```

### 인덱스를 처음부터 넣는 이유

직전 작업(2026-07-29)에서 `review_like`·`review_comment` 등에 `review_id` 인덱스가 없어
20만 행 기준 **292ms → 0.7ms** 차이가 났다. 같은 실수를 반복하지 않는다.

특히 `uq_report_reporter_target`은 **선두가 `reporter_id`라 `target_id` 기준 조회에서는 못 탄다.**
그래서 `idx_report_target`을 따로 둔다 — `review_like`의 `uq_review_like(user_id, review_id)`에서
겪은 것과 정확히 같은 함정이다.

---

## 4. 구현할 파일

### 4-1. enum 3개 — `src/main/kotlin/com/theo/log/domain/common/`

기존 컨벤션(`enum class X(val desc: String)`, 예: `CommentStatus.kt`)을 따른다.

```kotlin
// ReportTargetType.kt
enum class ReportTargetType(val desc: String) {
    REVIEW("리뷰"),
    COMMENT("댓글"),
}

// ReportReason.kt
enum class ReportReason(val desc: String) {
    ABUSE("욕설·비방"),
    SPAM("스팸·광고"),
    SEXUAL("음란물"),
    FLOOD("도배"),
    PRIVACY("개인정보 노출"),
    ETC("기타"),
}

// ReportStatus.kt
enum class ReportStatus(val desc: String) {
    PENDING("접수"),
    ACCEPTED("승인"),
    REJECTED("반려"),
}
```

> ⚠️ **미결정**: `ReportReason` 값 목록은 기획 확인이 필요하다. 문자열로 저장하므로
> 값 추가·변경에 DDL 변경은 필요 없다.

### 4-2. 엔티티 — `domain/jpa/entity/Report.kt`

```kotlin
@Entity
@Table(
    name = "report",
    uniqueConstraints = [
        UniqueConstraint(
            name = "uq_report_reporter_target",
            columnNames = ["reporter_id", "target_type", "target_id"],
        ),
    ],
    indexes = [
        // uq_report_reporter_target은 선두가 reporter_id라 대상 기준 조회에서 못 탄다
        Index(name = "idx_report_target", columnList = "target_type, target_id"),
        Index(name = "idx_report_status", columnList = "status"),
    ],
)
class Report(
    @Column(name = "reporter_id", nullable = false)
    val reporterId: Long,

    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, length = 16)
    val targetType: ReportTargetType,

    @Column(name = "target_id", nullable = false)
    val targetId: Long,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    val reason: ReportReason,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    var status: ReportStatus = ReportStatus.PENDING,

    @Column(name = "processed_by")
    var processedBy: Long? = null,

    var processedAt: LocalDateTime? = null,

    @Column(length = 500)
    var processMemo: String? = null,

) : BaseTimeEntity() {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0
}
```

**상태 변경 메서드(`process()`)는 지금 넣지 않는다.** 호출부가 없어 죽은 코드가 되므로
어드민 처리 API를 만들 때 함께 추가한다. 컬럼 자체는 스키마 요구사항이라 지금 만든다.

### 4-3. 리포지토리 — `domain/jpa/repository/ReportRepository.kt`

```kotlin
@Repository
interface ReportRepository : JpaRepository<Report, Long> {
    fun existsByReporterIdAndTargetTypeAndTargetId(
        reporterId: Long,
        targetType: ReportTargetType,
        targetId: Long,
    ): Boolean
}
```

### 4-4. 서비스 — `domain/jpa/service/ReportService.kt`

`ReviewService.kt` 패턴(얇은 도메인 서비스 + `@Transactional`)을 따른다.
비즈니스 예외는 이 프로젝트에서 **application 레이어가 던지므로**
(`UserApplication`의 `DUPLICATE_USER`, `ReviewApplication`의 `REVIEW_ACCESS_DENIED`)
서비스는 순수 CRUD만 갖는다.

```kotlin
@Service
class ReportService(val reportRepository: ReportRepository) {

    @Transactional
    fun create(report: Report): Report = reportRepository.save(report)

    @Transactional(readOnly = true)
    fun existsReport(reporterId: Long, targetType: ReportTargetType, targetId: Long): Boolean =
        reportRepository.existsByReporterIdAndTargetTypeAndTargetId(reporterId, targetType, targetId)
}
```

조회·집계 메서드(`countByTarget`, `findByStatus` 등)는 **API 단계에서 실제 사용처가 생길 때** 추가한다.

### 4-5. 문서 갱신

- **`src/main/resources/schema.sql`** — §3 DDL 추가
- **`../log-admin/docs/database-schema.md`** — ERD mermaid에 점선 관계 3개 추가
  (`users ||..o{ report`, `review ||..o{ report`, `review_comment ||..o{ report`)
  + 테이블 표 + 코드값(`ReportTargetType`/`ReportReason`/`ReportStatus`)

---

## 5. 검증 절차

1. `./gradlew compileKotlin` — 컴파일 통과
2. 앱 기동 → `ddl-auto: update`로 테이블 생성
   ```bash
   # application-local.yaml이 Docker 내부 호스트(mysql8)를 보고 있어 CLI로만 덮는다 (파일 수정 X)
   ./gradlew bootRun --args="--spring.profiles.active=local \
     --spring.datasource.url=jdbc:mysql://127.0.0.1:3306/log?useSSL=false&serverTimezone=Asia/Seoul&allowPublicKeyRetrieval=true"
   ```
3. 테이블·인덱스 3개 생성 확인
   ```bash
   docker exec mysql8 mysql -uroot -phappy -e "
     SELECT INDEX_NAME, SEQ_IN_INDEX, COLUMN_NAME FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA='log' AND TABLE_NAME='report' ORDER BY INDEX_NAME, SEQ_IN_INDEX;"
   ```
   → `uq_report_reporter_target`, `idx_report_target`, `idx_report_status`
4. UNIQUE 제약 동작 확인 — 같은 `(reporter_id, target_type, target_id)`로 두 번 INSERT 시
   두 번째가 `ERROR 1062 (Duplicate entry)`로 실패하는지. **확인 후 삽입 행 삭제해 원복**
5. `./gradlew test --tests "com.theo.log.domain.jpa.service.*"` — 기존 테스트 회귀 없음

> **단위 테스트는 이번에 추가하지 않는다.** `ReportService`는 분기·계산 로직이 없는 CRUD 위임이라
> 검증 가치가 낮다. 실제 검증 대상(DDL·제약·인덱스)은 3·4번 DB 확인으로 커버된다.
> 로직이 생기는 시점(중복 판정, 자기 신고 차단)은 API 단계이며 그때 테스트를 추가한다.
>
> `./gradlew build` 전체는 `LogApplicationTests.contextLoads`에서 실패한다 — 기본 프로파일에
> datasource 설정이 없는 **기존 문제**로 이 작업과 무관하다.

---

## 6. 알려진 이슈

### 해결됨 — 신고하기 API 구현(2026-07-31)

- **대상 존재 검증** ✅ `ReportApplication`이 `reviewService.getById` / `reviewCommentService.getById`로
  조회해 검증한다. 없으면 기존 `NoSuchElementException` → 404 흐름을 탄다.
- **자기 신고 차단** ✅ 대상 작성자 == 신고자면 `SELF_REPORT_NOT_ALLOWED`(400).
- **중복 신고 시 응답** ✅ `existsReport` 선검사 후 `DUPLICATE_REPORT`(409).
  DB UNIQUE는 최종 방어선으로 남는다(동시 요청 시 `DataIntegrityViolationException`이 그대로 500으로 나간다 —
  아래 미해결 3번).
- **엔드포인트 형태** ✅ 대상별 경로 분리 — `POST /reviews/{reviewId}/reports`,
  `POST /reviews/comments/{commentId}/reports`. `targetType`을 클라이언트가 보내지 않고 서버가 경로로 결정하므로
  `targetType`/`target_id` 조합이 어긋날 수 없다.

- **고아 신고 행** ✅ 대상 삭제 시 신고도 함께 지운다. 정리 책임은 기존 댓글 좋아요 정리와 같은 위치에 뒀다.
  - `ReviewCommentService.delete` / `deleteByReview` → 그 댓글들의 `COMMENT` 신고 삭제.
    댓글 ID를 아는 곳이 여기뿐이라 여기서 처리한다.
  - `ReviewApplication.deleteReview` → 해당 리뷰의 `REVIEW` 신고 삭제.
    (댓글 신고는 같은 메서드가 호출하는 `reviewCommentService.deleteByReview`가 처리한다)
- **동시 중복 신고** ✅ `ReportApplication`이 `DataIntegrityViolationException`을 잡아
  `DUPLICATE_REPORT`(409)로 변환한다. `GlobalExceptionHandler`에 두지 않은 이유는, 그 예외가
  `report`만의 것이 아니라 다른 테이블의 제약 위반까지 싸잡아 "중복 신고"로 응답하게 되기 때문이다.
  `report`의 유일한 제약이 `uq_report_reporter_target`이라 **저장 지점에서 잡을 때만** 중복 신고로 단정할 수 있다.

### 해결됨 — 어드민 신고 처리(2026-07-31)

- **어드민 처리 API** ✅ `AdminReportController`(`/admin/reports`) + `AdminReportApplication`.
  목록(status 필터·대상 원문·누적 신고 수), 승인, 반려, 승인 번복. `Report.process()`도 함께 추가.
- **승인 = 숨김(소프트)** ✅ 대상을 하드 딜리트하지 않고 `BLOCKED` 상태로 바꾼다.
  - `ReviewStatus.BLOCKED`, `CommentStatus.BLOCKED` 추가. **조회 쿼리는 한 줄도 고치지 않았다** —
    기존 쿼리가 이미 `PUBLISHED`/`ACTIVE`만 통과시키기 때문이다.
  - 근거: ①오판정 복구 ②반복 위반자 제재·분쟁 대응에 원문이 필요 ③하드 딜리트가 오히려 비싸다
    (연관 데이터 6종 연쇄 삭제 + 방금 처리한 신고 행까지 지워져 처리 이력이 사라진다).
- **승인 일괄 처리** ✅ 같은 대상에 쌓인 미처리 신고를 한 번에 승인한다. 5건이면 5번 누르게 하는 편이 실수를 부른다.
- **복구는 리뷰만** ✅ 댓글은 어드민 화면에 복구 수단을 두지 않는다(`RESTORE_NOT_ALLOWED`).
  데이터는 남아 있으므로 나중에 필요해지면 버튼만 추가하면 된다.

### 해결됨 — 댓글 삭제의 소프트 전환(2026-07-31)

신고 기능과 별개로, 댓글 삭제 자체를 소프트로 바꿨다. **신고당한 작성자가 스스로 지워 신고 이력을
없애는 회피 경로**가 있었기 때문이다(이전 §6 '고아 신고 행' 처리의 부작용).

- `CommentStatus`에 `DELETED`(댓글 작성자 본인) / `HIDDEN`(리뷰 작성자가 자기 리뷰에서 가림) 분리.
  같은 `DELETE` 엔드포인트에서 **호출자가 누구냐에 따라 서버가 상태를 정한다** — 클라이언트 변경 없음.
- 행이 남으므로 `ReviewCommentService`에서 댓글 신고 정리 로직을 뺐다. 이제 신고 이력이 보존된다.
- 근거: 리뷰 작성자에게 자기 글의 댓글 관리 권한은 필요하지만(신고로 대체하면 처리가 느리고,
  정책 위반이 아닌 건은 운영자가 판단할 근거가 없다), 삭제보다 숨김이 되돌릴 수 있고
  "비판 댓글만 골라 가리는" 패턴을 운영자가 볼 수 있다.

### 해결됨 — 회원 신고(2026-12-03)

- **대상 추가** ✅ `ReportTargetType.USER("회원")`. 같은 `report` 테이블을 쓴다(§2-1 설계 그대로, DDL 변경 없음).
  `target_id` = `target_owner_id` = 신고당한 `users.id`.
- **엔드포인트** ✅ `POST /users/{userId}/reports`. `ReportController`의 클래스 레벨 `@RequestMapping("/reviews")`를
  걷어내고 메서드마다 전체 경로를 적었다(기존 리뷰·댓글 경로는 그대로).
- **승인 = 기록만** ✅ 제재 없음. 승인해도 회원 상태는 바꾸지 않고 신고 행만 `ACCEPTED`가 된다.
  운영자가 어드민에서 누적 신고를 보고 제재를 판단한다. 복구(`restore`)는 되돌릴 조치가 없으므로 `RESTORE_NOT_ALLOWED`.
- **스냅샷** ✅ 접수 시점의 `닉네임`·`프로필 이미지 URL`을 `target_snapshot`에 남긴다.
  회원은 닉네임을 바꿀 수 있고, 탈퇴하면 `User.withdraw()`가 마스킹해 버리기 때문이다.
- **탈퇴 회원 신고 차단** ✅ `ALREADY_WITHDRAWN`(409). 이미 마스킹돼 판단 근거가 없다.
- **자기 신고** ✅ 기존 `SELF_REPORT_NOT_ALLOWED` 재사용. 메시지를 "본인 또는 본인이 작성한 글은…"으로 넓혔다.
- **신고 사유** — 기존 `ReportReason` 그대로. 회원 전용 사유(부적절한 닉네임·프로필, 사칭 등)는 기획 확정 후 추가.
- **재신고** — 기존 UNIQUE 그대로라 같은 회원은 1인 1회만 신고할 수 있다.

### 미해결 (다음 단계)

1. **정책성 규칙** — 신고 누적 N건 시 자동 숨김 등.
2. **리뷰 삭제는 여전히 하드 딜리트** — 작성자가 리뷰를 통째로 지우면 그 리뷰의 신고 행도 함께 사라진다.
   댓글에서 막은 회피 경로가 리뷰에는 그대로 남아 있다. 리뷰 삭제도 소프트로 바꾸면 닫힌다.
3. **운영자 식별** — `processed_by`가 항상 null이다. 어드민에 로그인이 없고 서버도 `X-User-Id` 헤더로만
   사용자를 받는데 어드민이 그 헤더를 보내지 않는다. 컬럼은 nullable이라 인증이 붙으면 채우면 된다.
4. **완전 삭제** — 개인정보 노출·불법촬영물처럼 원문 보존 자체가 위험한 경우를 위한 2단계 조치.
5. **`Review.visible` 죽은 필드** — 숨김용으로 만들어진 것으로 보이나 `val`이고 어떤 쿼리도 참조하지 않는다.
   이번 숨김은 `status`로 처리했다. 정리 여부는 별도 판단.
