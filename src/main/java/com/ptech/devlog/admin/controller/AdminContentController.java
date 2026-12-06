package com.ptech.devlog.admin.controller;

import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ptech.devlog.admin.dto.AdminDto;
import com.ptech.devlog.comment.service.CommentService;
import com.ptech.devlog.global.response.ApiResponse;
import com.ptech.devlog.post.service.PostService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

/**
 * 관리자 - 숨김 API: 글·댓글 숨김·해제 (API-411, 412)
 * 응답은 모두 ApiResponse(success, code, message, data) 형식
 *
 * 구현 방법: 각 메서드의 TODO 줄처럼 서비스 메서드를 만들고 호출 결과를 ApiResponse.ok(...)에 담는다.
 */
@Tag(name = "관리자 - 숨김", description = "글·댓글 숨김·해제 (API-411, 412)")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminContentController {

    private final PostService postService;
    private final CommentService commentService;

    @Operation(summary = "[API-411] 글 숨김·해제", description = "권한: ADMIN · 신고와 관계없이 직접 숨김·해제 (관리자는 내용을 수정하지 않음)")
    @PatchMapping("/posts/{postId}/hidden")
    public ApiResponse<Void> hidePost(
            @PathVariable Long postId,
            @Valid @RequestBody AdminDto.HiddenRequest request) {
        // TODO [API-411] return ApiResponse.ok(postService.changeHidden(postId, request));
        return ApiResponse.ok();
    }

    @Operation(summary = "[API-412] 댓글 숨김·해제", description = "권한: ADMIN")
    @PatchMapping("/comments/{commentId}/hidden")
    public ApiResponse<Void> hideComment(
            @PathVariable Long commentId,
            @Valid @RequestBody AdminDto.HiddenRequest request) {
        // TODO [API-412] return ApiResponse.ok(commentService.changeHidden(commentId, request));
        return ApiResponse.ok();
    }
}
