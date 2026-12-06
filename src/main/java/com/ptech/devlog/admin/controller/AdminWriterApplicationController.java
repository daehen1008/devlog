package com.ptech.devlog.admin.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ptech.devlog.admin.dto.AdminDto;
import com.ptech.devlog.global.response.ApiResponse;
import com.ptech.devlog.global.response.PageResponse;
import com.ptech.devlog.member.entity.WriterApplyStatus;
import com.ptech.devlog.member.service.MemberService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

/**
 * 관리자 - 작성자 신청 API: 작성자 신청 목록·처리 (API-404 ~ 405)
 * 응답은 모두 ApiResponse(success, code, message, data) 형식
 *
 * 구현 방법: 각 메서드의 TODO 줄처럼 서비스 메서드를 만들고 호출 결과를 ApiResponse.ok(...)에 담는다.
 */
@Tag(name = "관리자 - 작성자 신청", description = "작성자 신청 목록·처리 (API-404 ~ 405)")
@RestController
@RequestMapping("/api/admin/writer-applications")
@RequiredArgsConstructor
public class AdminWriterApplicationController {

    private final MemberService memberService;

    @Operation(summary = "[API-404] 작성자 신청 목록", description = "권한: ADMIN · status 기본 PENDING")
    @GetMapping
    public ApiResponse<PageResponse<AdminDto.WriterApplicationItem>> getApplications(
            @RequestParam(defaultValue = "PENDING") WriterApplyStatus status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        // TODO [API-404] return ApiResponse.ok(memberService.getWriterApplications(status, page, size));
        return ApiResponse.ok(null);
    }

    @Operation(summary = "[API-405] 작성자 신청 처리", description = "권한: ADMIN · 승인하면 역할이 USER → WRITER · 오류: 404 MEMBER_NOT_FOUND, 409(대기 중인 신청 없음)")
    @PatchMapping("/{memberId}")
    public ApiResponse<AdminDto.WriterApplicationProcessResponse> processApplication(
            @PathVariable Long memberId,
            @Valid @RequestBody AdminDto.WriterApplicationProcessRequest request) {
        // TODO [API-405] return ApiResponse.ok(memberService.processWriterApplication(memberId, request));
        return ApiResponse.ok(null);
    }
}
