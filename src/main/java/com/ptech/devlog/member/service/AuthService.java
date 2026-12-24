package com.ptech.devlog.member.service;

import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;

import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.global.security.JwtProvider;
import com.ptech.devlog.member.dto.AuthDto;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberStatus;
import com.ptech.devlog.member.repository.MemberRepository;

import lombok.RequiredArgsConstructor;

/**
 * 회원가입·로그인·중복 확인 (API-001 ~ 003)
 *
 * 조회 메서드는 클래스 기본값(readOnly = true)을 따르고,
 * 저장·수정·삭제 메서드에는 @Transactional을 따로 붙인다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    // 데이터베이스에서 회원 정보를 조회하기 위한 Repository
    private final MemberRepository memberRepository;

    // 입력한 비밀번호와 DB에 저장된 비밀번호 해시를 비교
    private final PasswordEncoder passwordEncoder;

    // JWT 토큰 생성 및 검증을 담당하는 클래스
    private final JwtProvider jwtProvider;

    /**
     * [API-002] 로그인
     * 이메일, 비밀번호 및 회원 상태를 확인하고
     * 로그인 성공 시 JWT 액세스 토큰을 반환한다.
     */
    @Transactional
    public AuthDto.LoginResponse login(AuthDto.LoginRequest request) {

        // 1. 이메일로 회원 조회
        // 해당 이메일이 존재하지 않으면 401 LOGIN_FAILED 반환
        Member member = memberRepository.findByEmail(request.email())
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.LOGIN_FAILED));

        // 2. 입력한 비밀번호와 DB에 저장된 비밀번호 해시 비교
        // 비밀번호가 일치하지 않으면 401 LOGIN_FAILED 반환
        if (!passwordEncoder.matches(
                request.password(), member.getPassword())) {

            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }

        // 3. 탈퇴 회원은 로그인할 수 없음
        if (member.getStatus() == MemberStatus.WITHDRAWN) {
            throw new BusinessException(ErrorCode.LOGIN_FAILED);
        }
     // 4. 정지 회원은 로그인할 수 없음
        if (member.getStatus() == MemberStatus.SUSPENDED) {
            throw new BusinessException(ErrorCode.ACCOUNT_SUSPENDED);
        }

        // 5. 로그인 성공 시 마지막 로그인 시간 갱신
        // JPA 변경 감지를 통해 DB에 자동으로 반영된다.
        member.updateLastLoginAt();

        // 6. 회원 번호와 권한을 이용하여 JWT 토큰 생성
        String accessToken = jwtProvider.generateToken(
                member.getId(), member.getRole());

        // 7. 로그인 응답에 포함할 회원 정보 생성
        AuthDto.LoginMember loginMember = new AuthDto.LoginMember(
                member.getId(),
                member.getUsername(),
                member.getNickname(),
                member.getRole()
        );

        // 8. JWT 토큰과 회원 정보를 로그인 응답 DTO로 반환
        return new AuthDto.LoginResponse(
                accessToken,
                "Bearer",
                jwtProvider.getExpiresIn(),
                loginMember
        );
    }
    
    /**
     * [API-001] 회원가입
     * 이메일 및 아이디 중복 확인 후 비밀번호를 암호화하고
     * 신규 회원 정보를 데이터베이스에 저장한다.
     */
    @Transactional
    public AuthDto.SignupResponse signup(AuthDto.SignupRequest request) {

        // 1. 이메일 중복 확인
        // 이미 존재하는 이메일이면 409 DUPLICATE_EMAIL 반환
        if (memberRepository.existsByEmail(request.email())) {
            throw new BusinessException(ErrorCode.DUPLICATE_EMAIL);
        }

        // 2. 아이디 중복 확인
        // 이미 존재하는 아이디이면 409 DUPLICATE_USERNAME 반환
        if (memberRepository.existsByUsername(request.username())) {
            throw new BusinessException(ErrorCode.DUPLICATE_USERNAME);
        }
        
     // 닉네임 HTML 태그 제거 및 유효성 검증
        String nickname = request.nickname();

        if (nickname == null || nickname.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        // 닉네임의 HTML 태그 제거 (NFR-005)
        nickname = Jsoup.clean(nickname, Safelist.none());
        nickname = Jsoup.parse(nickname).text().strip();

        // HTML 태그 제거 후 닉네임 유효성 재검증
        if (nickname.isBlank()
                || nickname.length() < 2
                || nickname.length() > 20) {

            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        // 3. 비밀번호 BCrypt 암호화(단방향 해싱)
        String encodedPassword = passwordEncoder.encode(request.password());

        // 4. 신규 회원 객체 생성
        // 기본 권한: USER
        // 기본 회원 상태: ACTIVE
        // 기본 작성자 신청 상태: NONE
        Member member = Member.builder()
                .email(request.email())
                .password(encodedPassword)
                .username(request.username())
                .nickname(nickname)
                .build();

        // 5. 신규 회원 정보를 데이터베이스에 저장
        Member savedMember;

        try {
            savedMember = memberRepository.saveAndFlush(member);

        } catch (DataIntegrityViolationException e) {

            // 동시 회원가입 시 발생하는 중복 저장 예외 처리
            throw handleSignupDuplicate(e);
        }

        // 6. 회원 번호와 아이디를 응답 DTO로 반환
        return new AuthDto.SignupResponse(
                savedMember.getId(),
                savedMember.getUsername()
        );
    }
    
    /**
     * 동시 회원가입 시 발생하는 중복 저장 예외 처리
     */
    private RuntimeException handleSignupDuplicate(
            DataIntegrityViolationException e) {

        Throwable cause = e;

        while (cause != null) {

            if (cause instanceof ConstraintViolationException violation) {

                // MySQL 중복 저장 오류(1062) 확인
                if (violation.getSQLException().getErrorCode() != 1062) {
                    return e;
                }

                String constraint = violation.getConstraintName();

                if (constraint != null) {

                    // 테이블명을 제외한 제약조건 이름 추출
                    constraint = constraint.substring(
                            constraint.lastIndexOf('.') + 1);

                    // 이메일 중복
                    if ("UKmbmcqelty0fbrvxp1q58dn57t"
                            .equalsIgnoreCase(constraint)) {
                        return new BusinessException(
                                ErrorCode.DUPLICATE_EMAIL);
                    }

                    // 아이디 중복
                    if ("UKgc3jmn7c2abyo3wf6syln5t2i"
                            .equalsIgnoreCase(constraint)) {
                        return new BusinessException(
                                ErrorCode.DUPLICATE_USERNAME);
                    }
                }
            }

            cause = cause.getCause();
        }

        // 기타 DB 오류는 기존 예외 처리 유지
        return e;
    }

    /**
     * [API-003] 이메일·아이디 중복 확인
     * 이메일 또는 아이디 중 하나를 전달받아
     * 데이터베이스에 존재하는지 확인하고 사용 가능 여부를 반환한다.
     */
    public AuthDto.AvailabilityResponse checkAvailability(
            String email, String username) {

        // 1. 이메일과 아이디의 입력 여부 확인
        // null, 빈 문자열, 공백만 있는 문자열은 입력하지 않은 것으로 처리
        boolean hasEmail = email != null && !email.isBlank();
        boolean hasUsername = username != null && !username.isBlank();

        // 2. 잘못된 요청 확인
        // 이메일과 아이디가 둘 다 없거나 둘 다 입력된 경우
        // 400 INVALID_INPUT 예외 발생
        if (hasEmail == hasUsername) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        // 3. 이메일 중복 확인
        // DB에 존재하지 않으면 true, 존재하면 false 반환
        if (hasEmail) {
            boolean available = !memberRepository.existsByEmail(email);

            return new AuthDto.AvailabilityResponse(available);
        }

        // 4. 아이디 중복 확인
        // DB에 존재하지 않으면 true, 존재하면 false 반환
        boolean available = !memberRepository.existsByUsername(username);

        return new AuthDto.AvailabilityResponse(available);
    }
    
}
