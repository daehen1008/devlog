package com.ptech.devlog.post.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

/**
 * 게시글 피드·상세·작성·수정·상태 변경·삭제·같은 카테고리의 글 (API-101 ~ 106, 111) + 관리자 글 숨김 (API-411)
 * - 조회수 중복 방지: POST_VIEW (POST_ID, VIEWER_KEY, VIEW_DATE) UNIQUE
 * - 카운트 증가: UPDATE ... SET VIEW_CNT = VIEW_CNT + 1 (@Modifying @Query)
 *
 * 조회 메서드는 클래스 기본값(readOnly = true)을 따르고,
 * 저장·수정·삭제 메서드에는 @Transactional을 따로 붙인다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    // TODO: Repository 주입 후 컨트롤러의 TODO에 적힌 메서드를 구현

}
