package com.ptech.devlog.member.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ptech.devlog.global.response.ApiResponse;
import com.ptech.devlog.member.dto.BlogDto;
import com.ptech.devlog.member.service.BlogService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

/**
 * 블로그 API: 블로그 정보 (API-021) · 글 목록은 v1.2에서 피드(API-101) username 조건으로 통합
 * 응답은 모두 ApiResponse(success, code, message, data) 형식
 *
 * 구현 방법: 각 메서드의 TODO 줄처럼 서비스 메서드를 만들고 호출 결과를 ApiResponse.ok(...)에 담는다.
 */
@Tag(name = "블로그", description = "블로그 정보 (API-021) · 글 목록은 v1.2에서 피드(API-101) username 조건으로 통합")
@RestController
@RequestMapping("/api/blogs/{username}")
@RequiredArgsConstructor
public class BlogController {

    private final BlogService blogService;

    @Operation(summary = "[API-021] 블로그 정보", description = "권한: 전체 · 오류: 404 MEMBER_NOT_FOUND(없는 회원·탈퇴 회원)")
    @GetMapping
    public ApiResponse<BlogDto.BlogInfoResponse> getBlog(
            @PathVariable String username) {
        // TODO [API-021] return ApiResponse.ok(blogService.getBlog(username));
        return ApiResponse.ok(null);
    }
}
