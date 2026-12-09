
package com.ptech.devlog.member.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

import com.ptech.devlog.global.entity.BaseTimeEntity;

@Entity
@Table(name = "member")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Member extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "member_id")
    private Long id;

    @Column(name = "email", nullable = false, unique = true, length = 100)
    private String email;

    @Column(name = "password", nullable = false, length = 255)
    private String password;

    @Column(name = "username", nullable = false, unique = true, length = 30)
    private String username;

    @Column(name = "nickname", nullable = false, length = 30)
    private String nickname;

    @Column(name = "bio", length = 300)
    private String bio;

    @Column(name = "profile_image_url", length = 500)
    private String profileImageUrl;

    // 회원 권한
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private MemberRole role = MemberRole.USER;

    // 회원 상태
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private MemberStatus status = MemberStatus.ACTIVE;

    // 작성자 신청 상태
    @Enumerated(EnumType.STRING)
    @Column(name = "writer_apply_status", nullable = false, length = 20)
    private WriterApplyStatus writerApplyStatus = WriterApplyStatus.NONE;

    @Column(name = "writer_apply_reason", length = 500)
    private String writerApplyReason;

    @Column(name = "writer_applied_at")
    private LocalDateTime writerAppliedAt;

    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;

    // 탈퇴 시각 (soft delete)
    @Column(name = "withdrawn_at")
    private LocalDateTime withdrawnAt;

    @Builder
    public Member(String email, String password, String username,
                  String nickname, String bio, String profileImageUrl) {
        this.email = email;
        this.password = password;
        this.username = username;
        this.nickname = nickname;
        this.bio = bio;
        this.profileImageUrl = profileImageUrl;
    }

    // ===== 도메인 메서드 =====

    /** 프로필 수정 */
    public void updateProfile(String nickname, String bio, String profileImageUrl) {
        this.nickname = nickname;
        this.bio = bio;
        this.profileImageUrl = profileImageUrl;
    }

    /** 비밀번호 변경 (암호화된 값을 넘길 것) */
    public void changePassword(String encodedPassword) {
        this.password = encodedPassword;
    }

    /** 로그인 시각 기록 */
    public void recordLogin() {
        this.lastLoginAt = LocalDateTime.now();
    }

    /** 기존 로그인 코드와의 호환성을 위한 메서드 */
    public void updateLastLoginAt() {
        recordLogin();
    }

    /** 작가 신청 (처음이거나 반려된 경우만 가능) */
    public void applyWriter(String reason) {
        if (this.writerApplyStatus == WriterApplyStatus.PENDING
                || this.writerApplyStatus == WriterApplyStatus.APPROVED) {
            throw new IllegalStateException("이미 신청했거나 승인된 회원입니다.");
        }

        this.writerApplyStatus = WriterApplyStatus.PENDING;
        this.writerApplyReason = reason;
        this.writerAppliedAt = LocalDateTime.now();
    }

    /** 작가 승인 (관리자) */
    public void approveWriter() {
        if (this.writerApplyStatus != WriterApplyStatus.PENDING) {
            throw new IllegalStateException("승인 대기 상태가 아닙니다.");
        }

        this.writerApplyStatus = WriterApplyStatus.APPROVED;

        if (this.role == MemberRole.USER) {
            this.role = MemberRole.WRITER;
        }
    }

    /** 작가 반려 (관리자) */
    public void rejectWriter() {
        if (this.writerApplyStatus != WriterApplyStatus.PENDING) {
            throw new IllegalStateException("승인 대기 상태가 아닙니다.");
        }

        this.writerApplyStatus = WriterApplyStatus.REJECTED;
    }

    /** 회원 정지 (관리자) */
    public void suspend() {
        this.status = MemberStatus.SUSPENDED;
    }

    /** 정지 해제 (관리자) */
    public void activate() {
        this.status = MemberStatus.ACTIVE;
    }

    /** 회원 탈퇴 (soft delete) */
    public void withdraw() {
        if (this.status == MemberStatus.WITHDRAWN) return;

        this.status = MemberStatus.WITHDRAWN;
        this.withdrawnAt = LocalDateTime.now();
    }

    /** 탈퇴 여부 확인 */
    public boolean isWithdrawn() {
        return this.status == MemberStatus.WITHDRAWN;
    }
}
