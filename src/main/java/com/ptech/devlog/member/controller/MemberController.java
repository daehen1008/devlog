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

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

/**
 * 회원 API: 내 정보·작성자 신청·내 글 관리 (API-011 ~ 016)
 * 응답은 모두 ApiResponse(success, code, message, data) 형식
 *
 * 구현 방법: 각 메서드의 TODO 줄처럼 서비스 메서드를 만들고 호출 결과를 ApiResponse.ok(...)에 담는다.
 */

@Tag(name = "회원", description = "내 정보·작성자 신청·내 글 관리 (API-011 ~ 016)")
@RestController
@RequestMapping("/api/members/me")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;

    /** [API-011] 로그인한 회원의 내 정보 조회 */
    @Operation(summary = "[API-011] 내 정보 조회", description = "권한: 회원")
    @GetMapping
    public ApiResponse<MemberDto.MyInfoResponse> getMyInfo(
            @AuthenticationPrincipal Long loginMemberId) {

        return ApiResponse.ok(memberService.getMyInfo(loginMemberId));
    }

    /** [API-012] 로그인한 회원의 내 정보 수정 */
    @Operation(summary = "[API-012] 내 정보 수정",
            description = "권한: 회원 · 닉네임, 소개글, 프로필 이미지")
    @PatchMapping
    public ApiResponse<MemberDto.MyInfoResponse> updateMyInfo(
            @AuthenticationPrincipal Long loginMemberId,
            @Valid @RequestBody MemberDto.UpdateRequest request) {

        return ApiResponse.ok(
                memberService.updateMyInfo(loginMemberId, request));
    }

    /** [API-013] 로그인한 회원의 비밀번호 변경 */
    @Operation(summary = "[API-013] 비밀번호 변경",
            description = "권한: 회원 · 현재 비밀번호가 틀리면 400 INVALID_INPUT")
    @PatchMapping("/password")
    public ApiResponse<Void> changePassword(
            @AuthenticationPrincipal Long loginMemberId,
            @Valid @RequestBody MemberDto.PasswordChangeRequest request) {

        // 1. 로그인한 회원의 비밀번호 변경
        memberService.changePassword(loginMemberId, request);

        // 2. 비밀번호 변경 성공 응답 반환
        return ApiResponse.ok();
    }

    /** [API-014] 로그인한 회원의 회원 탈퇴 */
    @Operation(summary = "[API-014] 회원 탈퇴",
            description = "권한: 회원 · 비밀번호가 틀리면 400 INVALID_INPUT · 작성한 글은 남고 작성자는 \"탈퇴한 사용자\"로 표시")
    @DeleteMapping
    public ApiResponse<Void> withdraw(
            @AuthenticationPrincipal Long loginMemberId,
            @Valid @RequestBody MemberDto.WithdrawRequest request) {

        // 1. 로그인한 회원의 회원 탈퇴 처리
        memberService.withdraw(loginMemberId, request);

        // 2. 회원 탈퇴 성공 응답 반환
        return ApiResponse.ok();
    }

    /** [API-015] 로그인한 회원의 작성자 신청 */
    @Operation(summary = "[API-015] 작성자 신청",
            description = "권한: USER · 오류: 409 ALREADY_APPLIED, 403 FORBIDDEN(이미 작성자·관리자)")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/writer-application")
    public ApiResponse<MemberDto.WriterApplyResponse> applyWriter(
            @AuthenticationPrincipal Long loginMemberId,
            @Valid @RequestBody MemberDto.WriterApplyRequest request) {

        // 1. 로그인한 회원의 작성자 신청 처리
        // 2. 작성자 신청 상태를 공통 응답 형식으로 반환
        return ApiResponse.ok(
                memberService.applyWriter(loginMemberId, request));
    }

    /** [API-016] 로그인한 작성자 및 관리자의 내 글 관리 목록 조회 */
    @Operation(
            summary = "[API-016] 내 글 관리 목록",
            description = "권한: WRITER, ADMIN · 임시저장·비공개·숨김 포함 · 삭제 제외 · status로 필터")
    @GetMapping("/posts")
    public ApiResponse<PageResponse<MemberDto.MyPostItem>> getMyPosts(
            @AuthenticationPrincipal Long loginMemberId,
            @RequestParam(required = false) PostStatus status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {

        // 1. 로그인한 작성자 또는 관리자의 본인 게시글 목록 조회
        // 2. 상태별 필터링 및 페이징 결과를 공통 응답 형식으로 반환
        return ApiResponse.ok(
                memberService.getMyPosts(
                        loginMemberId, status, page, size));
    }
}
