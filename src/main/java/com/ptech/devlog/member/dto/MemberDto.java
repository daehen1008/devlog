package com.ptech.devlog.member.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.ptech.devlog.category.dto.CategoryDto;
import com.ptech.devlog.member.entity.MemberRole;
import com.ptech.devlog.member.entity.WriterApplyStatus;
import com.ptech.devlog.post.entity.PostStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 회원(내 정보) API DTO (API-011 ~ 017) */
public class MemberDto {

    private MemberDto() {
    }

    /** [API-011] 내 정보 조회 응답 (API-012 수정 응답도 같은 형태) */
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
    public record UpdateRequest(
            @NotBlank(message = "닉네임은 필수입니다.")
            @Size(min = 2, max = 20, message = "닉네임은 2~20자입니다.")
            String nickname,

            @Size(max = 200, message = "소개글은 200자 이하입니다.")
            String bio,

            String profileImageUrl) {
    }

    /** [API-013] 비밀번호 변경 요청 */
    public record PasswordChangeRequest(
            @NotBlank(message = "현재 비밀번호는 필수입니다.")
            String currentPassword,

            @NotBlank(message = "새 비밀번호는 필수입니다.")
            @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z\\d]).{8,20}$",
                    message = "비밀번호는 8~20자, 영문·숫자·특수문자를 포함해야 합니다.")
            String newPassword) {
    }

    /** [API-014] 회원 탈퇴 요청 */
    public record WithdrawRequest(@NotBlank(message = "비밀번호는 필수입니다.") String password) {
    }

    /** [API-015] 작성자 신청 요청 */
    public record WriterApplyRequest(
            @NotBlank(message = "신청 사유는 필수입니다.")
            @Size(max = 500, message = "신청 사유는 500자 이하입니다.")
            String reason) {
    }

    /** [API-015] 작성자 신청 응답 */
    public record WriterApplyResponse(WriterApplyStatus status) {
    }

    /** [API-016] 내 글 관리 목록 항목: 피드 항목 + status, hidden, createdAt (임시저장·비공개 포함) */
    public record MyPostItem(
            Long postId,
            String title,
            String summary,
            String thumbnailUrl,
            CategoryDto.CategoryInfo category,
            List<String> tags,
            int likeCount,
            int commentCount,
            int viewCount,
            LocalDateTime publishedAt,
            PostStatus status,
            boolean hidden,
            LocalDateTime createdAt) {
    }

    /** [API-017] 내 북마크 목록 항목: 피드 항목 + bookmarkedAt (북마크한 최신순) */
    public record BookmarkItem(
            Long postId,
            String title,
            String summary,
            String thumbnailUrl,
            WriterResponse writer,
            CategoryDto.CategoryInfo category,
            List<String> tags,
            int likeCount,
            int commentCount,
            int viewCount,
            LocalDateTime publishedAt,
            LocalDateTime bookmarkedAt) {
    }
}
