package com.ptech.devlog.post.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ptech.devlog.global.response.ApiResponse;
import com.ptech.devlog.global.response.PageResponse;
import com.ptech.devlog.post.dto.PostDto;
import com.ptech.devlog.post.service.PostService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

/**
 * 게시글 API: 피드·상세·작성·수정·상태 변경·삭제 (API-101 ~ 106, 111)
 * 응답은 모두 ApiResponse(success, code, message, data) 형식
 *
 * 구현 방법: 각 메서드의 TODO 줄처럼 서비스 메서드를 만들고 호출 결과를 ApiResponse.ok(...)에 담는다.
 */
@Tag(name = "게시글", description = "피드·상세·작성·수정·상태 변경·삭제 (API-101 ~ 106, 111)")
@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    @Operation(summary = "[API-101] 피드 (글 목록)", description = "권한: 전체 · sort: latest / popular, period(popular일 때): week / month / all, category: slug")
    @GetMapping
    public ApiResponse<PageResponse<PostDto.FeedItem>> getFeed(
            @RequestParam(defaultValue = "latest") String sort,
            @RequestParam(defaultValue = "week") String period,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        // TODO [API-101] return ApiResponse.ok(postService.getFeed(sort, period, category, tag, keyword, page, size));
        return ApiResponse.ok(null);
    }

    @Operation(summary = "[API-102] 글 상세", description = "권한: 전체 · 조회수는 하루 1회, 본인 제외 · 오류: 404 POST_NOT_FOUND")
    @GetMapping("/{postId}")
    public ApiResponse<PostDto.DetailResponse> getPost(
            @PathVariable Long postId) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // 비회원 조회수 중복 방지용 viewerKey: 쿠키 또는 IP로 만들기
        // TODO [API-102] return ApiResponse.ok(postService.getPost(postId, loginMemberId, viewerKey));
        return ApiResponse.ok(null);
    }

    @Operation(summary = "[API-103] 글 작성", description = "권한: WRITER · status: DRAFT / PUBLISHED · 오류: 400 CATEGORY_NOT_AVAILABLE, 403 FORBIDDEN")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public ApiResponse<PostDto.CreateResponse> createPost(
            @Valid @RequestBody PostDto.CreateRequest request) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-103] return ApiResponse.ok(postService.createPost(loginMemberId, request));
        return ApiResponse.ok(null);
    }

    @Operation(summary = "[API-104] 글 수정", description = "권한: WRITER 본인 · 상태는 API-105로만 변경 · 오류: 403 FORBIDDEN, 404 POST_NOT_FOUND")
    @PutMapping("/{postId}")
    public ApiResponse<PostDto.IdResponse> updatePost(
            @PathVariable Long postId,
            @Valid @RequestBody PostDto.UpdateRequest request) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-104] return ApiResponse.ok(postService.updatePost(loginMemberId, postId, request));
        return ApiResponse.ok(null);
    }

    @Operation(summary = "[API-105] 글 상태 변경", description = "권한: WRITER 본인 · 전환 규칙 위반 시 409 INVALID_POST_STATUS_TRANSITION")
    @PatchMapping("/{postId}/status")
    public ApiResponse<PostDto.StatusResponse> changeStatus(
            @PathVariable Long postId,
            @Valid @RequestBody PostDto.StatusChangeRequest request) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-105] return ApiResponse.ok(postService.changeStatus(loginMemberId, postId, request));
        return ApiResponse.ok(null);
    }

    @Operation(summary = "[API-106] 글 삭제", description = "권한: WRITER 본인 · 상태를 DELETED로 바꾸는 소프트 삭제")
    @DeleteMapping("/{postId}")
    public ApiResponse<Void> deletePost(
            @PathVariable Long postId) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-106] return ApiResponse.ok(postService.deletePost(loginMemberId, postId));
        return ApiResponse.ok();
    }

    @Operation(summary = "[API-111] 같은 카테고리의 글", description = "권한: 전체 · limit 기본 4, 최대 10 · 심화 프로젝트에서 추천 결과로 교체")
    @GetMapping("/{postId}/related")
    public ApiResponse<List<PostDto.FeedItem>> getRelatedPosts(
            @PathVariable Long postId,
            @RequestParam(defaultValue = "4") int limit) {
        // TODO [API-111] return ApiResponse.ok(postService.getRelatedPosts(postId, limit));
        return ApiResponse.ok(null);
    }
}
