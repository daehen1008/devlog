package com.ptech.devlog.comment.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ptech.devlog.comment.dto.CommentDto;
import com.ptech.devlog.comment.service.CommentService;
import com.ptech.devlog.global.response.ApiResponse;
import com.ptech.devlog.global.response.PageResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

/**
 * 댓글 API: 댓글 목록·작성·수정·삭제 (API-201 ~ 204)
 * 응답은 모두 ApiResponse(success, code, message, data) 형식
 *
 * 구현 방법: 각 메서드의 TODO 줄처럼 서비스 메서드를 만들고 호출 결과를 ApiResponse.ok(...)에 담는다.
 */
@Tag(name = "댓글", description = "댓글 목록·작성·수정·삭제 (API-201 ~ 204)")
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @Operation(summary = "[API-201] 댓글 목록", description = "권한: 전체 · 일반 댓글을 등록순으로 페이징, 각 댓글에 대댓글(replies)을 모두 붙임")
    @GetMapping("/posts/{postId}/comments")
    public ApiResponse<PageResponse<CommentDto.CommentResponse>> getComments(
            @PathVariable Long postId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-201] return ApiResponse.ok(commentService.getComments(postId, loginMemberId, page, size));
        return ApiResponse.ok(null);
    }

    @Operation(summary = "[API-202] 댓글 작성", description = "권한: 회원 · parentId가 있으면 대댓글 · 오류: 400 REPLY_DEPTH_EXCEEDED, 404 POST_NOT_FOUND")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/posts/{postId}/comments")
    public ApiResponse<CommentDto.CreateResponse> createComment(
            @PathVariable Long postId,
            @Valid @RequestBody CommentDto.CreateRequest request) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-202] return ApiResponse.ok(commentService.createComment(loginMemberId, postId, request));
        return ApiResponse.ok(null);
    }

    @Operation(summary = "[API-203] 댓글 수정", description = "권한: 댓글 작성자 · 오류: 403 FORBIDDEN, 404 COMMENT_NOT_FOUND")
    @PatchMapping("/comments/{commentId}")
    public ApiResponse<Void> updateComment(
            @PathVariable Long commentId,
            @Valid @RequestBody CommentDto.UpdateRequest request) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-203] return ApiResponse.ok(commentService.updateComment(loginMemberId, commentId, request));
        return ApiResponse.ok();
    }

    @Operation(summary = "[API-204] 댓글 삭제", description = "권한: 댓글 작성자, 글 작성자, ADMIN · 대댓글이 있으면 \"삭제된 댓글입니다.\"로 표시")
    @DeleteMapping("/comments/{commentId}")
    public ApiResponse<Void> deleteComment(
            @PathVariable Long commentId) {
        // 로그인 회원: JWT 구현 후 @AuthenticationPrincipal 로 받기
        // TODO [API-204] return ApiResponse.ok(commentService.deleteComment(loginMemberId, commentId));
        return ApiResponse.ok();
    }
}
