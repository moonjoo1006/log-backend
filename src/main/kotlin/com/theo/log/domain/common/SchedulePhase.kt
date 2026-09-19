package com.theo.log.domain.common

/**
 * 오늘 기준 콘텐츠의 노출 진행 상태. 어드민 목록 정렬·표시·상태 탭 필터에 쓴다.
 * sortOrder 는 ContentRepository.findAdminContents 의 CASE 값과 같아야 한다. 어긋나면 탭이 엉뚱한 상태를 보여준다.
 */
enum class SchedulePhase(val sortOrder: Int) {
    /** 노출 중 */
    ONGOING(0),

    /** 노출 예정 */
    UPCOMING(1),

    /** 노출 중단 (status = OFF). 기간과 무관하게 노출되지 않는다. */
    SUSPENDED(2),

    /** 노출 종료 */
    ENDED(3),

    /** 스케줄 미등록 */
    NONE(4),
}
