package com.ptech.devlog.member.service;

import com.ptech.devlog.admin.dto.AdminDto;
import com.ptech.devlog.global.response.PageResponse;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberStatus;
import com.ptech.devlog.member.entity.WriterApplyStatus;
import com.ptech.devlog.member.entity.MemberRole;
import com.ptech.devlog.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;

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
    
    /** [API-403] 관리자 회원 정지·해제 */
    @Transactional
    public void changeStatus(Long memberId, MemberStatus status) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        // 탈퇴 회원은 상태를 바꿀 수 없음
        if (member.isWithdrawn()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        switch (status) {
            case SUSPENDED -> member.suspend();   // 정지
            case ACTIVE    -> member.activate();  // 해제
            default        -> throw new BusinessException(ErrorCode.INVALID_INPUT); // WITHDRAWN은 여기서 못 바꿈
        }
        // save() 안 해도 @Transactional 변경 감지로 DB 반영됨
    }
    
    /** [API-404] 작성자 신청 목록 - 신청일 최신순 */
    public PageResponse<AdminDto.WriterApplicationItem> getWriterApplications(
            WriterApplyStatus status, int page, int size) {

        // NONE은 신청 안 한 회원이라 목록 대상이 아님
        if (status == WriterApplyStatus.NONE) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        Pageable pageable = PageRequest.of(
                Math.max(page, 1) - 1,                    // 화면은 1부터, JPA는 0부터
                Math.min(Math.max(size, 1), 50),          // 최대 50개
                Sort.by(Sort.Direction.DESC, "writerAppliedAt", "id")); // 신청일 같으면 id로 순서 고정

        Page<Member> result = memberRepository.findByWriterApplyStatus(status, pageable);
        return PageResponse.from(result.map(AdminDto.WriterApplicationItem::from));
    }

    /** [API-405] 작성자 신청 처리 - 승인(USER → WRITER) / 반려 */
    @Transactional
    public AdminDto.WriterApplicationProcessResponse processWriterApplication(
            Long memberId, AdminDto.WriterApplicationProcessRequest request) {

        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        // 대기 중이 아니면 409 (엔티티의 IllegalStateException까지 가기 전에 막음)
        if (member.getWriterApplyStatus() != WriterApplyStatus.PENDING) {
            throw new BusinessException(ErrorCode.WRITER_APPLY_NOT_PENDING);
        }

        switch (request.status()) {
            case APPROVED -> member.approveWriter();  // 승인: role USER → WRITER
            case REJECTED -> member.rejectWriter();   // 반려: role 유지
            default       -> throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        return AdminDto.WriterApplicationProcessResponse.from(member);
    }
}