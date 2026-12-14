package com.ptech.devlog.post.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
import com.ptech.devlog.global.util.ViewerKeyGenerator;
import com.ptech.devlog.post.dto.PostDto;
import com.ptech.devlog.post.service.PostService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

/**
 * 게시글 API: 피드·상세·작성·수정·상태 변경·삭제 (API-101 ~ 106)
 * 응답은 모두 ApiResponse(success, code, message, data) 형식
 *
 * 구현 방법: 각 메서드의 TODO 줄처럼 서비스 메서드를 만들고 호출 결과를 ApiResponse.ok(...)에 담는다.
 */
@Tag(name = "게시글", description = "피드·상세·작성·수정·상태 변경·삭제 (API-101 ~ 106)")
@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    @Operation(summary = "[API-101] 피드 (글 목록)", description = "권한: 전체 · sort: latest / popular, period(popular일 때): week / month / all, category: slug, username: 블로그 페이지 글 목록 (v1.2에서 API-022 통합)")
    @GetMapping
    public ApiResponse<PageResponse<PostDto.FeedItem>> getFeed(
            @RequestParam(defaultValue = "latest") String sort,
            @RequestParam(defaultValue = "week") String period,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String username,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
    	return ApiResponse.ok(postService.getFeed(sort, period, category, tag, keyword, username, page, size));
    }

    @Operation(summary = "[API-102] 글 상세", description = "권한: 전체 · 조회수는 하루 1회, 본인 제외 · 오류: 404 POST_NOT_FOUND")
    @GetMapping("/{postId}")
    public ApiResponse<PostDto.DetailResponse> getPost(
            @PathVariable Long postId,
            @AuthenticationPrincipal Long loginMemberId,
            HttpServletRequest request) {
    	
    	String ip = extractClientIp(request);
    	String userAgent = request.getHeader("User-Agent");
    	String viewerKey = ViewerKeyGenerator.create(loginMemberId, ip, userAgent);
    	return ApiResponse.ok(postService.getPost(postId, loginMemberId, viewerKey));
    }

    @Operation(summary = "[API-103] 글 작성", description = "권한: WRITER · status: DRAFT / PUBLISHED · 오류: 400 CATEGORY_NOT_AVAILABLE, 403 FORBIDDEN")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public ApiResponse<PostDto.CreateResponse> createPost(
            @Valid @RequestBody PostDto.CreateRequest request,
            @AuthenticationPrincipal Long loginMemberId) { 
    	// Long loginMemberId = 1L;
    	return ApiResponse.ok(postService.createPost(loginMemberId, request));
    }

    @Operation(summary = "[API-104] 글 수정", description = "권한: WRITER 본인 · 상태는 API-105로만 변경 · 오류: 403 FORBIDDEN, 404 POST_NOT_FOUND")
    @PutMapping("/{postId}")
    public ApiResponse<PostDto.IdResponse> updatePost(
            @PathVariable Long postId,
            @AuthenticationPrincipal Long loginMemberId,
            @Valid @RequestBody PostDto.UpdateRequest request) {
    	
    	return ApiResponse.ok(postService.updatePost(loginMemberId, postId, request));
    }

    @Operation(summary = "[API-105] 글 상태 변경", description = "권한: WRITER 본인 · 전환 규칙 위반 시 409 INVALID_POST_STATUS_TRANSITION")
    @PatchMapping("/{postId}/status")
    public ApiResponse<PostDto.StatusResponse> changeStatus(
            @PathVariable Long postId,
            @AuthenticationPrincipal Long loginMemberId,
            @Valid @RequestBody PostDto.StatusChangeRequest request) {
    	return ApiResponse.ok(postService.changeStatus(loginMemberId, postId, request));
    }
    
    @Operation(summary = "[API-105] 글 상태 변경(관리자 글 숨김)", description = "권한: ADMIN Only")
    @PatchMapping("/{postId}/hide")
    public ResponseEntity<ApiResponse<PostDto.StatusResponse>> toggleHidePost(
    		@AuthenticationPrincipal Long loginMemberId,
    		@PathVariable Long postId){
    	var result = postService.toggleHidePost(loginMemberId, postId);
    	return ResponseEntity.ok(ApiResponse.ok(result));
    }

    @Operation(summary = "[API-106] 글 삭제", description = "권한: WRITER 본인 · 상태를 DELETED로 바꾸는 소프트 삭제")
    @DeleteMapping("/{postId}")
    public ApiResponse<Void> deletePost(
            @PathVariable Long postId,
            @AuthenticationPrincipal Long loginMemberId) {
    	
    	postService.deletePost(loginMemberId,postId);
        return ApiResponse.ok();
    }
    
    // viewerKey 생성용 Data(IP)추출 
    private String extractClientIp(HttpServletRequest request) {
    	String forwarded = request.getHeader("X-Forwarded-For");
    	if (forwarded != null && !forwarded.isBlank()) {
    		return forwarded.split(",")[0].trim();
    	}
    	return request.getRemoteAddr();
    }
    
}
