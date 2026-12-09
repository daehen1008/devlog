package com.ptech.devlog.report.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

import com.ptech.devlog.global.entity.BaseCreatedEntity;
import com.ptech.devlog.member.entity.Member;

/**
 * 신고 대상은 (target_type, target_id)로 게시글/댓글을 함께 가리키는 구조라
 * target_id에는 FK를 걸지 않음 (의도된 설계)
 */
@Entity
@Table(
    name = "report",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_report", columnNames = {"target_type", "target_id", "reporter_id"})
    }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Report extends BaseCreatedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "report_id")
    private Long id;

    // [수정] String -> Enum
    @Enumerated(EnumType.STRING)
    @Column(name = "target_type", nullable = false, length = 20)
    private ReportTargetType targetType;

    @Column(name = "target_id", nullable = false)
    private Long targetId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reporter_id", nullable = false, foreignKey = @ForeignKey(name = "fk_report_reporter"))
    private Member reporter;

    // [수정] String -> Enum
    @Enumerated(EnumType.STRING)
    @Column(name = "reason_type", nullable = false, length = 20)
    private ReportReasonType reasonType;

    @Column(name = "reason_detail", length = 500)
    private String reasonDetail;

    // [수정] String -> Enum, @ColumnDefault 제거 (다른 엔티티와 방식 통일)
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ReportStatus status = ReportStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "handled_by", foreignKey = @ForeignKey(name = "fk_report_handler"))
    private Member handledBy;

    @Column(name = "handled_at")
    private LocalDateTime handledAt;

    @Builder
    public Report(ReportTargetType targetType, Long targetId, Member reporter, ReportReasonType reasonType, String reasonDetail) {
        // [추가] 기타 사유는 상세 내용 필수
        if (reasonType == ReportReasonType.ETC && (reasonDetail == null || reasonDetail.isBlank())) {
            throw new IllegalArgumentException("기타 사유는 상세 내용을 입력해야 합니다.");
        }
        this.targetType = targetType;
        this.targetId = targetId;
        this.reporter = reporter;
        this.reasonType = reasonType;
        this.reasonDetail = reasonDetail;
    }

    // ===== [추가] 도메인 메서드 =====

    /** 신고 처리 (관리자) - result는 ACCEPTED 또는 REJECTED */
    public void handle(Member admin, ReportStatus result) {
        if (this.status != ReportStatus.PENDING) {
            throw new IllegalStateException("이미 처리된 신고입니다.");
        }
        if (result == ReportStatus.PENDING) {
            throw new IllegalArgumentException("처리 결과는 ACCEPTED 또는 REJECTED여야 합니다.");
        }
        this.status = result;
        this.handledBy = admin;
        this.handledAt = LocalDateTime.now();
    }
}
