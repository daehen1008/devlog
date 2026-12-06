package com.ptech.devlog.admin.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ptech.devlog.global.response.ApiResponse;
import com.ptech.devlog.global.response.PageResponse;
import com.ptech.devlog.report.dto.ReportDto;
import com.ptech.devlog.report.entity.ReportStatus;
import com.ptech.devlog.report.entity.ReportTargetType;
import com.ptech.devlog.report.service.ReportService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

/**
 * 관리자 - 신고 API: 신고 목록·처리·상세 (API-409, 410, 413)
 * 응답은 모두 ApiResponse(success, code, message, data) 형식
 *
 * 구현 방법: 각 메서드의 TODO 줄처럼 서비스 메서드를 만들고 호출 결과를 ApiResponse.ok(...)에 담는다.
 */
@Tag(name = "관리자 - 신고", description = "신고 목록·처리·상세 (API-409, 410, 413)")
@RestController
@RequestMapping("/api/admin/reports")
@RequiredArgsConstructor
public class AdminReportController {

    private final ReportService reportService;

    @Operation(summary = "[API-409] 신고 목록", description = "권한: ADMIN · status 기본 PENDING")
    @GetMapping
    public ApiResponse<PageResponse<ReportDto.AdminListItem>> getReports(
            @RequestParam(defaultValue = "PENDING") ReportStatus status,
            @RequestParam(required = false) ReportTargetType targetType,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        // TODO [API-409] return ApiResponse.ok(reportService.getReportsForAdmin(status, targetType, page, size));
        return ApiResponse.ok(null);
    }

    @Operation(summary = "[API-410] 신고 처리", description = "권한: ADMIN · ACCEPT면 대상 숨김 + 같은 대상의 대기 신고를 모두 ACCEPTED로 처리")
    @PatchMapping("/{reportId}")
    public ApiResponse<Void> processReport(
            @PathVariable Long reportId,
            @Valid @RequestBody ReportDto.ProcessRequest request) {
        // TODO [API-410] return ApiResponse.ok(reportService.processReport(reportId, request));
        return ApiResponse.ok();
    }

    @Operation(summary = "[API-413] 신고 상세 (원문 보기)", description = "권한: ADMIN · 숨김·삭제된 대상도 원문을 보여줌 · 오류: 404")
    @GetMapping("/{reportId}")
    public ApiResponse<ReportDto.DetailResponse> getReport(
            @PathVariable Long reportId) {
        // TODO [API-413] return ApiResponse.ok(reportService.getReportDetail(reportId));
        return ApiResponse.ok(null);
    }
}
