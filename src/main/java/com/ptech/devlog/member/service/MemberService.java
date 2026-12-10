package com.ptech.devlog.member.service;

import com.ptech.devlog.admin.dto.AdminDto;
import com.ptech.devlog.global.response.PageResponse;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberStatus;
import com.ptech.devlog.member.entity.MemberRole;
import com.ptech.devlog.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 내 정보·탈퇴·작성자 신청·내 글/북마크 목록 (API-011 ~ 017) + 관리자 회원 관리 (API-401 ~ 405)
 * TODO: PostRepository, BookmarkRepository 주입
 *
 * 조회 메서드는 클래스 기본값(readOnly = true)을 따르고,
 * 저장·수정·삭제 메서드에는 @Transactional을 따로 붙인다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberService {

    private final MemberRepository memberRepository;

    /** [API-401] 관리자 회원 목록 - keyword(이메일·아이디·닉네임), role, status 조건 검색 */
    public PageResponse<AdminDto.MemberItem> getMembersForAdmin(
            String keyword, MemberRole role, MemberStatus status, int page, int size) {

        String kw = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        Pageable pageable = PageRequest.of(
                Math.max(page, 1) - 1,                    // 화면은 1부터, JPA는 0부터
                Math.min(Math.max(size, 1), 50),          // 최대 50개
                Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<Member> result = memberRepository.searchForAdmin(kw, role, status, pageable);
        return PageResponse.from(result.map(AdminDto.MemberItem::from));
    }

    // TODO: 나머지 API-011 ~ 016, 403 ~ 405 메서드 구현
}