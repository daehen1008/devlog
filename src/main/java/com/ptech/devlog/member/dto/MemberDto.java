package com.ptech.devlog.member.dto;

import java.time.LocalDateTime;

import com.ptech.devlog.post.entity.Post;
import com.ptech.devlog.member.entity.MemberRole;
import com.ptech.devlog.member.entity.WriterApplyStatus;
import com.ptech.devlog.post.entity.PostStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;

/** 회원(내 정보) API DTO (API-011 ~ 016) */
public class MemberDto {

    private MemberDto() {
    }

    /** [API-011] 내 정보 조회 응답 (API-012 수정 응답도 같은 형태) */
    @Schema(name = "MemberMyInfoResponse", description = "[API-011, 012] 내 정보 응답")
    public record MyInfoResponse(
            Long memberId,
            String email,
            String username,
            String nickname,
            String bio,
            String profileImageUrl,
            MemberRole role,
            WriterApplyStatus writerApplyStatus) {
    }

    /** [API-012] 내 정보 수정 요청 */
    @Schema(name = "MemberUpdateRequest", description = "[API-012] 내 정보 수정 요청")
    public record UpdateRequest(
            @NotBlank(message = "닉네임은 필수입니다.")
            @Size(min = 2, max = 20, message = "닉네임은 2~20자입니다.")
            String nickname,

            @Size(max = 200, message = "소개글은 200자 이하입니다.")
            String bio,

            @Size(max = 500, message = "프로필 이미지 URL은 500자 이하입니다.")
            String profileImageUrl) {
            }
    

    /** [API-013] 비밀번호 변경 요청 */
    @Schema(name = "MemberPasswordChangeRequest", description = "[API-013] 비밀번호 변경 요청")
    public record PasswordChangeRequest(
            @NotBlank(message = "현재 비밀번호는 필수입니다.")
            String currentPassword,

            @NotBlank(message = "새 비밀번호는 필수입니다.")
            @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z\\d]).{8,20}$",
                    message = "비밀번호는 8~20자, 영문·숫자·특수문자를 포함해야 합니다.")
            String newPassword) {
    }

    /** [API-014] 회원 탈퇴 요청 */
    @Schema(name = "MemberWithdrawRequest", description = "[API-014] 회원 탈퇴 요청")
    public record WithdrawRequest(@NotBlank(message = "비밀번호는 필수입니다.") String password) {
    }

    /** [API-015] 작성자 신청 요청 */
    @Schema(name = "MemberWriterApplyRequest", description = "[API-015] 작성자 신청 요청")
    public record WriterApplyRequest(
            @NotBlank(message = "신청 사유는 필수입니다.")
            @Size(max = 500, message = "신청 사유는 500자 이하입니다.")
            String reason) {
    }

    /** [API-015] 작성자 신청 응답 */
    @Schema(name = "MemberWriterApplyResponse", description = "[API-015] 작성자 신청 응답")
    public record WriterApplyResponse(WriterApplyStatus status) {
    }
    /**
     * [API-016] 내 글 관리 목록 항목
     * 기존 피드 항목 + status, hidden, createdAt
     */
    @Schema(name = "MemberMyPostItem", description = "[API-016] 내 글 관리 목록 항목")
    public record MyPostItem(
            Long id,
            String title,
            String summary,
            String thumbnailUrl,
            Long writerId,
            String writerUsername,
            String writerNickname,
            Long categoryId,
            String categorySlug,
            Integer viewCnt,
            Integer likeCnt,
            Integer commentCnt,
            LocalDateTime publishedAt,
            PostStatus status,
            boolean hidden,
            LocalDateTime createdAt) {

        public static MyPostItem from(Post post) {

            return new MyPostItem(
                    post.getId(),
                    post.getTitle(),
                    post.getSummary(),
                    post.getThumbnailUrl(),

                    post.getWriter() != null
                            ? post.getWriter().getId()
                            : null,

                    post.getWriter() != null
                            ? post.getWriter().getUsername()
                            : null,

                    post.getWriter() != null
                            ? (post.getWriter().isWithdrawn()
                                    ? "탈퇴한 사용자"
                                    : post.getWriter().getNickname())
                            : null,

                    post.getCategory() != null
                            ? post.getCategory().getId()
                            : null,

                    post.getCategory() != null
                            ? post.getCategory().getSlug()
                            : null,

                    post.getViewCnt(),
                    post.getLikeCnt(),
                    post.getCommentCnt(),
                    post.getPublishedAt(),
                    post.getStatus(),
                    post.isHidden(),
                    post.getCreatedAt()
            );
        }
    }
}
