package com.ptech.devlog.admin.dto;

import java.time.LocalDateTime;

import com.ptech.devlog.comment.entity.Comment;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberStatus;
import com.ptech.devlog.member.entity.MemberRole;
import com.ptech.devlog.member.entity.WriterApplyStatus;
import com.ptech.devlog.post.entity.Post;
import com.ptech.devlog.post.entity.PostStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;

/** 관리자 API DTO (API-401 ~ 405, 411, 412, 416, 417) */
public class AdminDto {

    private AdminDto() {
    }

    /** [API-401] 관리자 회원 목록 항목 */
    @Schema(name = "AdminMemberItem", description = "[API-401] 관리자 회원 목록 항목")
    public record MemberItem(
            Long memberId,
            String email,
            String username,
            String nickname,
            MemberRole role,
            MemberStatus status,
            LocalDateTime createdAt,
            LocalDateTime lastLoginAt
    ) {
        /** Member 엔티티 → 응답 DTO 변환 */
        public static MemberItem from(Member m) {
            return new MemberItem(
                    m.getId(),
                    m.getEmail(),
                    m.getUsername(),
                    m.getNickname(),
                    m.getRole(),
                    m.getStatus(),
                    m.getCreatedAt(),
                    m.getLastLoginAt()
            );
        }
    }

    /** [API-403] 회원 정지·해제 요청 (ACTIVE / SUSPENDED) */
    @Schema(name = "AdminMemberStatusChangeRequest", description = "[API-403] 회원 정지·해제 요청")
    public record MemberStatusChangeRequest(
            @NotNull(message = "상태는 필수입니다.") MemberStatus status,
            @Size(max = 200, message = "사유는 200자 이하입니다.") String reason) {
    }

    /** [API-404] 작성자 신청 목록 항목 */
    @Schema(name = "AdminWriterApplicationItem", description = "[API-404] 작성자 신청 목록 항목")
    public record WriterApplicationItem(
            Long memberId,
            String username,
            String nickname,
            String writerApplyReason,
            LocalDateTime writerAppliedAt
    ) {
        public static WriterApplicationItem from(Member m) {
            return new WriterApplicationItem(
                    m.getId(),
                    m.getUsername(),
                    m.getNickname(),
                    m.getWriterApplyReason(),
                    m.getWriterAppliedAt()
            );
        }
    }

    /** [API-405] 작성자 신청 처리 요청: APPROVED(승인) 또는 REJECTED(반려) */
    @Schema(name = "AdminWriterApplicationProcessRequest", description = "[API-405] 작성자 신청 처리 요청 (APPROVED / REJECTED)")
    public record WriterApplicationProcessRequest(
            @NotNull(message = "처리 상태는 필수입니다.")
            WriterApplyStatus status
    ) {
    }

    /** [API-405] 작성자 신청 처리 응답 */
    @Schema(name = "AdminWriterApplicationProcessResponse", description = "[API-405] 작성자 신청 처리 응답")
    public record WriterApplicationProcessResponse(
            Long memberId,
            WriterApplyStatus writerApplyStatus,
            MemberRole role
    ) {
        public static WriterApplicationProcessResponse from(Member m) {
            return new WriterApplicationProcessResponse(m.getId(), m.getWriterApplyStatus(), m.getRole());
        }
    }

    /** [API-411, 412] 글·댓글 숨김·해제 요청 */
    @Schema(name = "AdminHiddenRequest", description = "[API-411, 412] 글·댓글 숨김·해제 요청")
    public record HiddenRequest(@NotNull(message = "숨김 여부는 필수입니다.") Boolean hidden) {
    }

    /** [API-416] 관리자 글 목록 항목 (본문은 내려주지 않음) */
    @Schema(name = "AdminContentsPostItem", description = "[API-416] 관리자 글 목록 항목")
    public record ContentsPostItem(
            Long postId,
            String title,
            String writerUsername,
            String writerNickname,
            PostStatus status,
            boolean hidden,
            LocalDateTime createdAt
    ) {
        /** Post 엔티티 → 응답 DTO 변환 (작성자는 쿼리에서 fetch join으로 같이 가져옴) */
        public static ContentsPostItem from(Post p) {
            return new ContentsPostItem(
                    p.getId(),
                    p.getTitle(),
                    p.getWriter().getUsername(),
                    p.getWriter().getNickname(),
                    p.getStatus(),
                    p.isHidden(),
                    p.getCreatedAt()
            );
        }
    }

    /** [API-417] 관리자 댓글 목록 항목 */
    @Schema(name = "AdminContentsCommentItem", description = "[API-417] 관리자 댓글 목록 항목")
    public record ContentsCommentItem(
            Long commentId,
            Long postId,
            String content,
            String writerUsername,
            String writerNickname,
            boolean hidden,
            LocalDateTime createdAt
    ) {
        /** Comment 엔티티 → 응답 DTO 변환 (작성자는 쿼리에서 fetch join으로 같이 가져옴) */
        public static ContentsCommentItem from(Comment c) {
            return new ContentsCommentItem(
                    c.getId(),
                    c.getPost().getId(),
                    c.getContent(),
                    c.getWriter().getUsername(),
                    c.getWriter().getNickname(),
                    c.isHidden(),
                    c.getCreatedAt()
            );
        }
    }
}
