package com.ptech.devlog.admin.dto;

import java.time.LocalDateTime;

import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberStatus;
import com.ptech.devlog.member.entity.MemberRole;
import com.ptech.devlog.member.entity.WriterApplyStatus;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 관리자 API DTO (API-401 ~ 405, 411, 412) */
public class AdminDto {

    private AdminDto() {
    }

    /** [API-401] 관리자 회원 목록 항목 */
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

    /** [API-402] 회원 역할 변경 요청 */
    public record RoleChangeRequest(@NotNull(message = "역할은 필수입니다.") MemberRole role) {
    }

    /** [API-403] 회원 정지·해제 요청 (ACTIVE / SUSPENDED) */
    public record MemberStatusChangeRequest(
            @NotNull(message = "상태는 필수입니다.") MemberStatus status,
            @Size(max = 200, message = "사유는 200자 이하입니다.") String reason) {
    }

    /** [API-404] 작성자 신청 목록 항목 */
    public record WriterApplicationItem(
            Long memberId,
            String username,
            String nickname,
            String reason,
            LocalDateTime appliedAt) {
    }

    /** [API-405] 작성자 신청 처리 요청 (true: 승인, false: 반려) */
    public record WriterApplicationProcessRequest(@NotNull(message = "승인 여부는 필수입니다.") Boolean approved) {
    }

    /** [API-405] 작성자 신청 처리 응답 */
    public record WriterApplicationProcessResponse(Long memberId, MemberRole role, WriterApplyStatus status) {
    }

    /** [API-411, 412] 글·댓글 숨김·해제 요청 */
    public record HiddenRequest(@NotNull(message = "숨김 여부는 필수입니다.") Boolean hidden) {
    }
}
