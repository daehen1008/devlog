package com.ptech.devlog.report.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ptech.devlog.global.response.ApiResponse;
import com.ptech.devlog.report.dto.ReportDto;
import com.ptech.devlog.report.service.ReportService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

/**
 * 신고 API: 신고하기 (API-304)
 * 응답은 모두 ApiResponse(success, code, message, data) 형식
 *
 * 구현 방법: 각 메서드의 TODO 줄처럼 서비스 메서드를 만들고 호출 결과를 ApiResponse.ok(...)에 담는다.
 */
@Tag(name = "신고", description = "신고하기 (API-304)")
@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportService reportService;

    @Operation(summary = "[API-304] 신고하기", description = "권한: 회원 · 오류: 409 ALREADY_REPORTED, 404 POST_NOT_FOUND / COMMENT_NOT_FOUND")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public ApiResponse<ReportDto.CreateResponse> report(
            @Valid @RequestBody ReportDto.CreateRequest request) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-304] return ApiResponse.ok(reportService.report(loginMemberId, request));
        return ApiResponse.ok(null);
    }
}
