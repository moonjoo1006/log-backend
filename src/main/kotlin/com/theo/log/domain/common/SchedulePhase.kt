package com.theo.log.domain.common

/** 오늘 기준 콘텐츠의 노출 진행 상태. 어드민 목록 정렬·표시에 쓴다. */
enum class SchedulePhase {
    /** 노출 중 */
    ONGOING,

    /** 노출 예정 */
    UPCOMING,

    /** 노출 중단 (status = OFF). 기간과 무관하게 노출되지 않는다. */
    SUSPENDED,

    /** 노출 종료 */
    ENDED,

    /** 스케줄 미등록 */
    NONE,
}
