package com.ptech.devlog.admin.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ptech.devlog.admin.dto.AdminDto;
import com.ptech.devlog.comment.service.CommentService;
import com.ptech.devlog.global.response.ApiResponse;
import com.ptech.devlog.global.response.PageResponse;
import com.ptech.devlog.post.service.PostService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

/**
 * 관리자 - 콘텐츠 API: 글·댓글 목록, 숨김·해제 (API-411, 412, 416, 417)
 * 응답은 모두 ApiResponse(success, code, message, data) 형식
 */
@Tag(name = "관리자 - 콘텐츠", description = "글·댓글 목록, 숨김·해제 (API-411, 412, 416, 417)")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminContentController {

    private final PostService postService;
    private final CommentService commentService;

    @Operation(summary = "[API-416] 글 목록", description = "권한: ADMIN · keyword: 제목·본문 · 삭제된 글 제외, 숨김 글 포함")
    @GetMapping("/posts")
    public ApiResponse<PageResponse<AdminDto.ContentsPostItem>> getPosts(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(postService.getPostsForAdmin(keyword, page, size));
    }

    @Operation(summary = "[API-417] 댓글 목록", description = "권한: ADMIN · keyword: 댓글 내용 · 삭제된 댓글 제외, 숨김 댓글 포함")
    @GetMapping("/comments")
    public ApiResponse<PageResponse<AdminDto.ContentsCommentItem>> getComments(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(commentService.getCommentsForAdmin(keyword, page, size));
    }

    @Operation(summary = "[API-411] 글 숨김·해제", description = "권한: ADMIN · 신고와 관계없이 직접 숨김·해제 (관리자는 내용을 수정하지 않음)")
    @PatchMapping("/posts/{postId}/hidden")
    public ApiResponse<Void> hidePost(
            @PathVariable Long postId,
            @Valid @RequestBody AdminDto.HiddenRequest request) {
        postService.changeHidden(postId, request.hidden());
        return ApiResponse.ok();
    }

    @Operation(summary = "[API-412] 댓글 숨김·해제", description = "권한: ADMIN · 오류: 404 COMMENT_NOT_FOUND")
    @PatchMapping("/comments/{commentId}/hidden")
    public ApiResponse<Void> hideComment(
            @PathVariable Long commentId,
            @Valid @RequestBody AdminDto.HiddenRequest request) {
        commentService.changeHidden(commentId, request.hidden());
        return ApiResponse.ok();
    }
}
