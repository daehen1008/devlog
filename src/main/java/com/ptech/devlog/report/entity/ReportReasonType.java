package com.ptech.devlog.report.entity;

/** 신고 사유 (ERD 7장 코드 정의) */
public enum ReportReasonType {
    SPAM,       // 스팸·홍보
    ABUSE,      // 욕설·비방
    COPYRIGHT,  // 저작권 침해
    ETC         // 기타 (reason_detail 필수)
}
