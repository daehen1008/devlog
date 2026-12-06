package com.ptech.devlog.member.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

/**
 * 내 정보·탈퇴·작성자 신청·내 글/북마크 목록 (API-011 ~ 017) + 관리자 회원 관리 (API-401 ~ 405)
 * TODO: MemberRepository, PostRepository, BookmarkRepository 주입
 *
 * 조회 메서드는 클래스 기본값(readOnly = true)을 따르고,
 * 저장·수정·삭제 메서드에는 @Transactional을 따로 붙인다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberService {

    // TODO: Repository 주입 후 컨트롤러의 TODO에 적힌 메서드를 구현

}
