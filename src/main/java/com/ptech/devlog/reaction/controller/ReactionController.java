package com.ptech.devlog.reaction.controller;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ptech.devlog.global.response.ApiResponse;
import com.ptech.devlog.reaction.dto.ReactionDto;
import com.ptech.devlog.reaction.service.ReactionService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

/**
 * 좋아요·북마크 API: 좋아요·북마크 (API-107 ~ 110)
 * 응답은 모두 ApiResponse(success, code, message, data) 형식
 *
 * 구현 방법: 각 메서드의 TODO 줄처럼 서비스 메서드를 만들고 호출 결과를 ApiResponse.ok(...)에 담는다.
 */
@Tag(name = "좋아요·북마크", description = "좋아요·북마크 (API-107 ~ 110)")
@RestController
@RequestMapping("/api/posts/{postId}")
@RequiredArgsConstructor
public class ReactionController {

    private final ReactionService reactionService;

    @Operation(summary = "[API-107] 좋아요", description = "권한: 회원 · 발행 글만 · 오류: 409 ALREADY_LIKED, 404 POST_NOT_FOUND")
    @PostMapping("/likes")
    public ApiResponse<ReactionDto.LikeResponse> like(
            @PathVariable Long postId) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-107] return ApiResponse.ok(reactionService.like(loginMemberId, postId));
        return ApiResponse.ok(null);
    }

    @Operation(summary = "[API-108] 좋아요 취소", description = "권한: 회원 · 오류: 404 LIKE_NOT_FOUND")
    @DeleteMapping("/likes")
    public ApiResponse<ReactionDto.LikeResponse> unlike(
            @PathVariable Long postId) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-108] return ApiResponse.ok(reactionService.unlike(loginMemberId, postId));
        return ApiResponse.ok(null);
    }

    @Operation(summary = "[API-109] 북마크", description = "권한: 회원 · 오류: 409 ALREADY_BOOKMARKED")
    @PostMapping("/bookmarks")
    public ApiResponse<ReactionDto.BookmarkResponse> bookmark(
            @PathVariable Long postId) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-109] return ApiResponse.ok(reactionService.bookmark(loginMemberId, postId));
        return ApiResponse.ok(null);
    }

    @Operation(summary = "[API-110] 북마크 취소", description = "권한: 회원 · 오류: 404 BOOKMARK_NOT_FOUND")
    @DeleteMapping("/bookmarks")
    public ApiResponse<ReactionDto.BookmarkResponse> unbookmark(
            @PathVariable Long postId) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-110] return ApiResponse.ok(reactionService.unbookmark(loginMemberId, postId));
        return ApiResponse.ok(null);
    }
}
