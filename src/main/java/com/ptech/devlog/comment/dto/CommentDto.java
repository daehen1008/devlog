package com.ptech.devlog.comment.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.ptech.devlog.member.dto.WriterResponse;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;

/** 댓글 API DTO (API-201 ~ 204) */
public class CommentDto {

    private CommentDto() {
    }

    /**
     * [API-201] 댓글 목록 항목
     * - 삭제된 댓글: deleted=true, content="삭제된 댓글입니다.", writer=null
     * - 숨김 댓글: content="관리자에 의해 숨겨진 댓글입니다."
     * - replies: 대댓글 목록 (대댓글의 replies는 빈 배열)
     */
    @Schema(name = "CommentResponse", description = "[API-201] 댓글 목록 항목 (replies: 대댓글 목록)")
    public record CommentResponse(
            Long commentId,
            String content,
            WriterResponse writer,
            boolean deleted,
            boolean isOwner,
            boolean canDelete,
            LocalDateTime createdAt,
            List<CommentResponse> replies) {
    }

    /** [API-202] 댓글 작성 요청 (parentId가 있으면 대댓글) */
    @Schema(name = "CommentCreateRequest", description = "[API-202] 댓글 작성 요청 (parentId가 있으면 대댓글)")
    public record CreateRequest(
            @NotBlank(message = "댓글 내용은 필수입니다.")
            @Size(max = 1000, message = "댓글은 1,000자 이하입니다.")
            String content,

            Long parentId) {
    }

    /** [API-202] 댓글 작성 응답 */
    @Schema(name = "CommentCreateResponse", description = "[API-202] 댓글 작성 응답")
    public record CreateResponse(Long commentId) {
    }

    /** [API-203] 댓글 수정 요청 */
    @Schema(name = "CommentUpdateRequest", description = "[API-203] 댓글 수정 요청")
    public record UpdateRequest(
            @NotBlank(message = "댓글 내용은 필수입니다.")
            @Size(max = 1000, message = "댓글은 1,000자 이하입니다.")
            String content) {
    }
}
