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
import com.ptech.devlog.member.entity.MemberStatus;
import com.ptech.devlog.member.entity.MemberRole;
import com.ptech.devlog.member.service.MemberService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

/**
 * 관리자 - 회원 API: 회원 목록·역할 변경·정지 (API-401 ~ 403)
 * 응답은 모두 ApiResponse(success, code, message, data) 형식
 *
 * 구현 방법: 각 메서드의 TODO 줄처럼 서비스 메서드를 만들고 호출 결과를 ApiResponse.ok(...)에 담는다.
 */
@Tag(name = "관리자 - 회원", description = "회원 목록·역할 변경·정지 (API-401 ~ 403)")
@RestController
@RequestMapping("/api/admin/members")
@RequiredArgsConstructor
public class AdminMemberController {

    private final MemberService memberService;

    @Operation(summary = "[API-401] 회원 목록", description = "권한: ADMIN · keyword: 이메일·아이디·닉네임")
    @GetMapping
    public ApiResponse<PageResponse<AdminDto.MemberItem>> getMembers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) MemberRole role,
            @RequestParam(required = false) MemberStatus status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        // TODO [API-401] 
    	return ApiResponse.ok(memberService.getMembersForAdmin(keyword, role, status, page, size));
        // return ApiResponse.ok(null);
    }

    @Operation(summary = "[API-402] 회원 역할 변경", description = "권한: ADMIN · 자기 자신의 역할은 변경 불가(403)")
    @PatchMapping("/{memberId}/role")
    public ApiResponse<Void> changeRole(
            @PathVariable Long memberId,
            @Valid @RequestBody AdminDto.RoleChangeRequest request) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-402] return ApiResponse.ok(memberService.changeRole(loginMemberId, memberId, request));
        return ApiResponse.ok();
    }

    @Operation(summary = "[API-403] 회원 정지·해제", description = "권한: ADMIN · SUSPENDED(정지) / ACTIVE(해제), 정지 회원은 로그인 불가")
    @PatchMapping("/{memberId}/status")
    public ApiResponse<Void> changeStatus(
            @PathVariable Long memberId,
            @Valid @RequestBody AdminDto.MemberStatusChangeRequest request) {
        // TODO [API-403] return ApiResponse.ok(memberService.changeStatus(memberId, request));
        return ApiResponse.ok();
    }
}
