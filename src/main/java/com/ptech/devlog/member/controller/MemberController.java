package com.ptech.devlog.member.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import com.ptech.devlog.global.response.ApiResponse;
import com.ptech.devlog.global.response.PageResponse;
import com.ptech.devlog.member.dto.MemberDto;
import com.ptech.devlog.member.service.MemberService;
import com.ptech.devlog.post.entity.PostStatus;
import com.ptech.devlog.stats.dto.StatsDto;
import com.ptech.devlog.stats.service.StatsService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

/**
 * 회원 API: 내 정보·작성자 신청·내 글/북마크·작성자 통계 (API-011 ~ 018)
 * 응답은 모두 ApiResponse(success, code, message, data) 형식
 *
 * 구현 방법: 각 메서드의 TODO 줄처럼 서비스 메서드를 만들고 호출 결과를 ApiResponse.ok(...)에 담는다.
 */

@Tag(name = "회원", description = "내 정보·작성자 신청·내 글/북마크·작성자 통계 (API-011 ~ 018)")
@RestController
@RequestMapping("/api/members/me")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;
    private final StatsService statsService;

    @Operation(summary = "[API-011] 내 정보 조회", description = "권한: 회원")
    @GetMapping
    public ApiResponse<MemberDto.MyInfoResponse> getMyInfo() {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-011] return ApiResponse.ok(memberService.getMyInfo(loginMemberId));
        return ApiResponse.ok(null);
    }

    @Operation(summary = "[API-012] 내 정보 수정", description = "권한: 회원 · 닉네임, 소개글, 프로필 이미지")
    @PatchMapping
    public ApiResponse<MemberDto.MyInfoResponse> updateMyInfo(
            @Valid @RequestBody MemberDto.UpdateRequest request) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-012] return ApiResponse.ok(memberService.updateMyInfo(loginMemberId, request));
        return ApiResponse.ok(null);
    }

    @Operation(summary = "[API-013] 비밀번호 변경", description = "권한: 회원 · 현재 비밀번호가 틀리면 400 INVALID_INPUT")
    @PatchMapping("/password")
    public ApiResponse<Void> changePassword(
            @Valid @RequestBody MemberDto.PasswordChangeRequest request) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-013] return ApiResponse.ok(memberService.changePassword(loginMemberId, request));
        return ApiResponse.ok();
    }

    @Operation(summary = "[API-014] 회원 탈퇴", description = "권한: 회원 · 작성한 글은 남고 작성자는 \"탈퇴한 사용자\"로 표시")
    @DeleteMapping
    public ApiResponse<Void> withdraw(
            @Valid @RequestBody MemberDto.WithdrawRequest request) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-014] return ApiResponse.ok(memberService.withdraw(loginMemberId, request));
        return ApiResponse.ok();
    }

    @Operation(summary = "[API-015] 작성자 신청", description = "권한: USER · 오류: 409 ALREADY_APPLIED, 403 FORBIDDEN(이미 작성자·관리자)")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/writer-application")
    public ApiResponse<MemberDto.WriterApplyResponse> applyWriter(
            @Valid @RequestBody MemberDto.WriterApplyRequest request) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-015] return ApiResponse.ok(memberService.applyWriter(loginMemberId, request));
        return ApiResponse.ok(null);
    }

    @Operation(summary = "[API-016] 내 글 관리 목록", description = "권한: WRITER · 임시저장·비공개 포함, status로 필터")
    @GetMapping("/posts")
    public ApiResponse<PageResponse<MemberDto.MyPostItem>> getMyPosts(
            @RequestParam(required = false) PostStatus status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-016] return ApiResponse.ok(memberService.getMyPosts(loginMemberId, status, page, size));
        return ApiResponse.ok(null);
    }

    @Operation(summary = "[API-017] 내 북마크 목록", description = "권한: 회원 · 북마크한 최신순")
    @GetMapping("/bookmarks")
    public ApiResponse<PageResponse<MemberDto.BookmarkItem>> getMyBookmarks(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-017] return ApiResponse.ok(memberService.getMyBookmarks(loginMemberId, page, size));
        return ApiResponse.ok(null);
    }

    @Operation(summary = "[API-018] 작성자 통계", description = "권한: WRITER · period: week(최근 7일) / month(최근 30일)")
    @GetMapping("/stats")
    public ApiResponse<StatsDto.StatsResponse> getMyStats(
            @RequestParam(defaultValue = "week") String period) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-018] return ApiResponse.ok(statsService.getWriterStats(loginMemberId, period));
        return ApiResponse.ok(null);
    }
}
