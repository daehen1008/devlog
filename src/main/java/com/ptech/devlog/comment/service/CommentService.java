package com.ptech.devlog.comment.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

/**
 * 댓글 목록·작성·수정·삭제 (API-201 ~ 204) + 관리자 댓글 숨김 (API-412)
 * - 대댓글은 1단계까지만 (대댓글의 답글 → REPLY_DEPTH_EXCEEDED)
 *
 * 조회 메서드는 클래스 기본값(readOnly = true)을 따르고,
 * 저장·수정·삭제 메서드에는 @Transactional을 따로 붙인다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommentService {

    // TODO: Repository 주입 후 컨트롤러의 TODO에 적힌 메서드를 구현

}
