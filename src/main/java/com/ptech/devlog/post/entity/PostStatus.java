package com.ptech.devlog.post.entity;

/** 게시글 상태: 임시저장 → 발행 ↔ 비공개 → 삭제(소프트 삭제) */
public enum PostStatus {
    DRAFT,
    PUBLISHED,
    PRIVATE,
    DELETED
}
