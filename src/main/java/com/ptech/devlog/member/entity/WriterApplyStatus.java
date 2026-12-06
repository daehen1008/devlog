package com.ptech.devlog.member.entity;

/** 작성자 신청 상태: 신청 전 / 대기 / 승인 / 반려 */
public enum WriterApplyStatus {
    NONE,
    PENDING,
    APPROVED,
    REJECTED
}
