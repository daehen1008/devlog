package com.ptech.devlog.reaction.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

/**
 * 좋아요·북마크 (API-107 ~ 110)
 * - 중복 요청은 UNIQUE 제약 위반을 잡아 409로 변환
 * - LIKE_CNT는 UPDATE ... SET LIKE_CNT = LIKE_CNT + 1 로 증가
 *
 * 조회 메서드는 클래스 기본값(readOnly = true)을 따르고,
 * 저장·수정·삭제 메서드에는 @Transactional을 따로 붙인다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReactionService {

    // TODO: Repository 주입 후 컨트롤러의 TODO에 적힌 메서드를 구현

}
