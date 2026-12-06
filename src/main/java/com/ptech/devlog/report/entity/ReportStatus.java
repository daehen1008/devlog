package com.ptech.devlog.report.entity;

/** 신고 처리 상태: 대기 / 승인(숨김 처리) / 반려 */
public enum ReportStatus {
    PENDING,
    ACCEPTED,
    REJECTED
}
