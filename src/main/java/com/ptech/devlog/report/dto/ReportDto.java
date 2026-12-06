package com.ptech.devlog.report.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.ptech.devlog.report.entity.ReportReasonType;
import com.ptech.devlog.report.entity.ReportStatus;
import com.ptech.devlog.report.entity.ReportTargetType;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 신고 API DTO (API-304, 409, 410, 413) */
public class ReportDto {

    private ReportDto() {
    }

    /** [API-304] 신고하기 요청 */
    public record CreateRequest(
            @NotNull(message = "신고 대상 구분은 필수입니다.") ReportTargetType targetType,
            @NotNull(message = "신고 대상 ID는 필수입니다.") Long targetId,
            @NotNull(message = "신고 사유는 필수입니다.") ReportReasonType reasonType,
            @Size(max = 500, message = "상세 사유는 500자 이하입니다.") String reasonDetail) {
    }

    /** [API-304] 신고하기 응답 */
    public record CreateResponse(Long reportId) {
    }

    /** [API-409] 관리자 신고 목록 항목 */
    public record AdminListItem(
            Long reportId,
            ReportTargetType targetType,
            Long targetId,
            String targetPreview,
            ReportReasonType reasonType,
            String reasonDetail,
            String reporterUsername,
            long reportCount,
            LocalDateTime createdAt) {
    }

    /** [API-410] 신고 처리 동작: 승인(대상 숨김) / 반려 */
    public enum ReportAction {
        ACCEPT,
        REJECT
    }

    /** [API-410] 신고 처리 요청 */
    public record ProcessRequest(@NotNull(message = "처리 동작은 필수입니다. (ACCEPT / REJECT)") ReportAction action) {
    }

    /** [API-413] 신고 상세 응답 */
    public record DetailResponse(
            Long reportId,
            ReportStatus status,
            ReportTargetType targetType,
            Long targetId,
            Target target,
            List<ReportLine> reports) {
    }

    /** 신고 대상 원문 (숨김·삭제된 대상도 관리자에게는 보여줌) */
    public record Target(
            String title,
            String content,
            String writerUsername,
            boolean hidden,
            boolean deleted,
            LocalDateTime createdAt) {
    }

    /** 같은 대상에 들어온 신고 한 건 */
    public record ReportLine(
            String reporterUsername,
            ReportReasonType reasonType,
            String reasonDetail,
            LocalDateTime createdAt) {
    }
}
