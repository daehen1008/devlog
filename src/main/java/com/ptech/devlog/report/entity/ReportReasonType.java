package com.ptech.devlog.report.entity;

public enum ReportReasonType {
    SPAM,       // 스팸/광고
    ABUSE,      // 욕설/비방
    ADULT,      // 음란물
    COPYRIGHT,  // 저작권 침해
    ETC         // 기타 (reason_detail 필수)
}
