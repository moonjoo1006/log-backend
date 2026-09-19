package com.theo.log.controller.admin

import com.theo.log.application.ScheduleApplication
import com.theo.log.controller.response.AdminScheduleListItemResponse
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDate

@Tag(name = "Admin - Schedule", description = "어드민 스케줄 API")
@RestController
@RequestMapping("/admin/schedules")
class AdminScheduleController(
    val scheduleApplication: ScheduleApplication,
) {

    @Operation(
        summary = "기간 내 스케줄 조회 (어드민 달력)",
        description = "from ~ to 와 하루라도 겹치는 스케줄을 시작일 순으로 반환한다. 중단(OFF)된 스케줄도 포함한다. " +
            "스케줄 등록·수정은 PUT /admin/contents/{contentId}/schedule 을 쓴다.",
    )
    @ApiResponses(
        ApiResponse(responseCode = "200", description = "조회 성공"),
    )
    @GetMapping
    fun getSchedules(
        @Parameter(description = "조회 시작일 (yyyy-MM-dd)")
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) from: LocalDate,
        @Parameter(description = "조회 종료일 (yyyy-MM-dd, 이 날 포함)")
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) to: LocalDate,
    ): List<AdminScheduleListItemResponse> {
        return scheduleApplication.getAdminSchedules(from, to)
    }
}
