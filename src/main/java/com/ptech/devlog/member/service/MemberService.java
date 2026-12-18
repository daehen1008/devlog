package com.ptech.devlog.member.service;

import java.net.URI;
import java.net.URISyntaxException;

import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ptech.devlog.admin.dto.AdminDto;
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.global.response.PageResponse;
import com.ptech.devlog.member.dto.MemberDto;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberRole;
import com.ptech.devlog.member.entity.MemberStatus;
import com.ptech.devlog.member.entity.WriterApplyStatus;
import com.ptech.devlog.member.repository.MemberRepository;
import com.ptech.devlog.post.Repository.PostRepository;
import com.ptech.devlog.post.entity.Post;
import com.ptech.devlog.post.entity.PostStatus;

import lombok.RequiredArgsConstructor;

/**
 * 내 정보·탈퇴·작성자 신청·내 글/북마크 목록 (API-011 ~ 017) + 관리자 회원 관리 (API-401 ~ 405)
 * TODO: BookmarkRepository 주입
 *
 * 조회 메서드는 클래스 기본값(readOnly = true)을 따르고,
 * 저장·수정·삭제 메서드에는 @Transactional을 따로 붙인다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MemberService {

	private final MemberRepository memberRepository;
	private final PasswordEncoder passwordEncoder;
	private final PostRepository postRepository;
    
    /** [API-011] 로그인한 회원의 내 정보 조회 */
    public MemberDto.MyInfoResponse getMyInfo(Long memberId) {

        // 1. JWT 인증을 통해 전달받은 회원 ID로 회원 조회
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        // 2. 조회한 회원 정보를 응답 DTO로 변환하여 반환
        return toMyInfoResponse(member);
    }

    /** [API-012] 로그인한 회원의 내 정보 수정 */
    @Transactional
    public MemberDto.MyInfoResponse updateMyInfo(
            Long memberId, MemberDto.UpdateRequest request) {

        // 1. JWT 인증을 통해 전달받은 회원 ID로 회원 조회
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        // 2. 요청 DTO에서 닉네임 가져오기
        String nickname = request.nickname();

        // 3. 닉네임 미입력 방지
        if (nickname == null || nickname.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        // 4. 닉네임의 HTML 태그 제거 (NFR-005)
        nickname = Jsoup.clean(nickname, Safelist.none());
        nickname = Jsoup.parse(nickname).text().strip();

        // 5. HTML 태그 제거 후 닉네임 유효성 재검증
        if (nickname.isBlank()
                || nickname.length() < 2
                || nickname.length() > 20) {

            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        // 6. 소개글 처리
        // 생략 또는 null이면 기존 값 유지
        String bio = member.getBio();

        if (request.bio() != null) {

            bio = request.bio().strip();

            // 빈 문자열 또는 공백만 입력한 경우 삭제
            if (bio.isBlank()) {
                bio = null;
            }
        }

        // 7. 프로필 이미지 URL 처리
        // 생략 또는 null이면 기존 값 유지
        String profileImageUrl = member.getProfileImageUrl();

        if (request.profileImageUrl() != null) {

            profileImageUrl = request.profileImageUrl().strip();

            // 빈 문자열 또는 공백만 입력한 경우 삭제
            if (profileImageUrl.isBlank()) {

                profileImageUrl = null;

            } else {

                // 새로 입력한 프로필 이미지 URL 검증
                validateProfileImageUrl(profileImageUrl);
            }
        }

        // 8. 회원 프로필 정보 수정
        // 이메일, 아이디, 비밀번호, 회원 권한은 변경하지 않음
        member.updateProfile(nickname, bio, profileImageUrl);

        // 9. 수정된 회원 정보를 응답 DTO로 변환하여 반환
        // JPA 변경 감지를 통해 DB에 자동 반영
        return toMyInfoResponse(member);
    }
    
    /** [API-013] 로그인한 회원의 비밀번호 변경 */
    @Transactional
    public void changePassword(
            Long memberId,
            MemberDto.PasswordChangeRequest request) {

        // 1. JWT 인증을 통해 전달받은 회원 ID로 회원 조회
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        // 2. 현재 비밀번호와 DB에 저장된 암호화 비밀번호 비교
        if (!passwordEncoder.matches(
                request.currentPassword(),
                member.getPassword())) {

            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        // 3. 새 비밀번호 BCrypt 암호화
        String encodedPassword =
                passwordEncoder.encode(request.newPassword());

        // 4. 회원 비밀번호 변경
        member.changePassword(encodedPassword);

        // 5. JPA 변경 감지를 통해 DB에 자동 반영
    }
    
    /**
     * [API-012] 프로필 이미지 URL 유효성 검증
     * HTTP 및 HTTPS 형식의 주소만 허용
     */
    private void validateProfileImageUrl(String profileImageUrl) {

        try {

            // 문자열을 URI 객체로 변환
            URI uri = new URI(profileImageUrl);

            // URL 프로토콜 확인
            String scheme = uri.getScheme();

            // HTTP 또는 HTTPS 주소인지 확인
            boolean validScheme =
                    "http".equalsIgnoreCase(scheme)
                    || "https".equalsIgnoreCase(scheme);

            // 프로토콜, 호스트 및 사용자 인증 정보 검증
            if (!validScheme
                    || uri.getHost() == null
                    || uri.getUserInfo() != null) {

                throw new BusinessException(ErrorCode.INVALID_INPUT);
            }

        } catch (URISyntaxException e) {

            // 올바르지 않은 URL 형식
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }
      
    /** 회원 엔티티를 내 정보 응답 DTO로 변환 (API-011, API-012 공통) */
    private MemberDto.MyInfoResponse toMyInfoResponse(Member member) {

        return new MemberDto.MyInfoResponse(
                member.getId(),
                member.getEmail(),
                member.getUsername(),
                member.getNickname(),
                member.getBio(),
                member.getProfileImageUrl(),
                member.getRole(),
                member.getWriterApplyStatus()
        );
    }
    
    /** [API-014] 로그인한 회원의 회원 탈퇴 */
    @Transactional
    public void withdraw(
            Long memberId,
            MemberDto.WithdrawRequest request) {

        // 1. JWT 인증을 통해 전달받은 회원 ID로 회원 조회
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        // 2. 현재 비밀번호와 DB에 저장된 암호화 비밀번호 비교
        if (!passwordEncoder.matches(
                request.password(),
                member.getPassword())) {

            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        // 3. 회원 탈퇴 처리 (Soft Delete)
        // 회원 상태를 WITHDRAWN으로 변경하고 탈퇴 시간 기록
        member.withdraw();

        // 4. JPA 변경 감지를 통해 DB에 자동 반영
        // 회원 행과 기존 작성 게시글은 삭제하지 않음
    }
    
    /** [API-015] 로그인한 회원의 작성자 신청 */
    @Transactional
    public MemberDto.WriterApplyResponse applyWriter(
            Long memberId,
            MemberDto.WriterApplyRequest request) {

        // 1. JWT 인증을 통해 전달받은 회원 ID로 회원 조회
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        // 2. 작성자 신청 권한 확인
        // USER만 신청 가능하며 WRITER, ADMIN은 신청 불가능
        if (member.getRole() != MemberRole.USER) {

            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        // 3. 기존 작성자 신청 상태 확인
        // 승인 대기 중이거나 이미 승인된 경우 재신청 불가능
        if (member.getWriterApplyStatus() == WriterApplyStatus.PENDING
                || member.getWriterApplyStatus() == WriterApplyStatus.APPROVED) {

            throw new BusinessException(ErrorCode.ALREADY_APPLIED);
        }

        // 4. 신청 사유 유효성 검증
        String reason = request.reason();

        if (reason == null
                || reason.isBlank()
                || reason.length() > 500) {

            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        // 5. 작성자 신청 처리
        // NONE 또는 REJECTED 상태에서 신청 가능
        // 신청 상태, 신청 사유, 신청 시간 기록
        member.applyWriter(reason.strip());

        // 6. JPA 변경 감지를 통해 DB에 자동 반영

        // 7. 작성자 신청 상태를 응답 DTO로 반환
        return new MemberDto.WriterApplyResponse(
                member.getWriterApplyStatus()
        );
    }
    
    /**
     * [API-016] 로그인한 작성자의 내 글 관리 목록 조회
     *
     * - WRITER 권한만 조회 가능
     * - 본인이 작성한 게시글만 조회
     * - 삭제된 게시글 제외
     * - 임시저장, 비공개, 숨김 게시글 포함
     * - 상태별 필터링 및 최신순 페이징
     */
    public PageResponse<MemberDto.MyPostItem> getMyPosts(
            Long memberId,
            PostStatus status,
            int page,
            int size) {

        // 1. JWT 인증을 통해 전달받은 회원 ID로 회원 조회
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        // 2. 작성자 권한 확인
        // 작성자 및 관리자만 내 글 관리 가능
        if (member.getRole() != MemberRole.WRITER
                && member.getRole() != MemberRole.ADMIN) {

            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        
        // 3. 페이징 및 최신순 정렬 설정
        Pageable pageable = PageRequest.of(
                Math.max(page, 1) - 1,
                Math.min(Math.max(size, 1), 50),
                Sort.by(
                        Sort.Direction.DESC,
                        "createdAt",
                        "id"
                )
        );

        // 4. 본인이 작성한 게시글 조회
        // DELETED 상태는 항상 제외
        // status가 null이면 전체 상태 조회
        Page<Post> result = postRepository.findMyPosts(
                memberId,
                PostStatus.DELETED,
                status,
                pageable
        );

        // 5. 게시글 엔티티를 응답 DTO로 변환
        // 공통 페이징 응답 형식으로 반환
        return PageResponse.from(
                result.map(MemberDto.MyPostItem::from)
        );
    }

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