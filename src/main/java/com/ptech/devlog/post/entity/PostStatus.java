package com.ptech.devlog.post.entity;

/** 글 상태 (ERD 7장 코드 정의, 요구사항 4.2 상태 전환 규칙) */
public enum PostStatus {
    DRAFT,      // 임시저장
    PUBLISHED,  // 발행
    PRIVATE,    // 비공개 (발행했다가 숨긴 글, 본인만 조회)
    DELETED;    // 삭제 (소프트 삭제, 최종 상태)

    /** 현재 상태에서 next로 바꿀 수 있는지 (요구사항 4.2) */
    public boolean canChangeTo(PostStatus next) {
        return switch (this) {
            case DRAFT     -> next == PUBLISHED || next == DELETED;
            case PUBLISHED -> next == PRIVATE   || next == DELETED;   // 임시저장으로 되돌리기 불가
            case PRIVATE   -> next == PUBLISHED || next == DELETED;
            case DELETED   -> false;                                   // 복구 불가 (기본 프로젝트 범위 밖)
        };
    }
}
