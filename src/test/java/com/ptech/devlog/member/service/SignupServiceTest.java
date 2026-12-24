package com.ptech.devlog.member.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.global.security.JwtProvider;
import com.ptech.devlog.member.dto.AuthDto;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberRole;
import com.ptech.devlog.member.entity.MemberStatus;
import com.ptech.devlog.member.entity.WriterApplyStatus;
import com.ptech.devlog.member.repository.MemberRepository;

/**
 * 회원가입 및 로그인 서비스 단위 테스트
 *
 * 실제 데이터베이스에 연결하지 않고
 * Mockito를 이용하여 서비스 로직을 검증한다.
 */
@ExtendWith(MockitoExtension.class)
class SignupServiceTest {

    // 실제 Repository 대신 사용할 가상 객체
    @Mock
    private MemberRepository memberRepository;

    // 비밀번호 암호화 처리를 위한 가상 객체
    @Mock
    private PasswordEncoder passwordEncoder;

    // JWT 처리를 위한 가상 객체
    @Mock
    private JwtProvider jwtProvider;

    // 테스트 대상 서비스
    @InjectMocks
    private AuthService authService;

    /**
     * 공통 회원가입 요청 데이터 생성
     */
    private AuthDto.SignupRequest createSignupRequest() {

        return new AuthDto.SignupRequest(
                "test@devlog.com",
                "Test1234!",
                "testuser",
                "테스트회원"
        );
    }

    /**
     * 정상 회원가입 시 Repository의 동작을 설정한다.
     *
     * 이메일 및 아이디 중복 없음,
     * DB 저장 시 회원 번호 자동 생성 등을 흉내 낸다.
     */
    private void mockSuccessfulSignup(
            AuthDto.SignupRequest request) {

        when(memberRepository.existsByEmail(request.email()))
                .thenReturn(false);

        when(memberRepository.existsByUsername(request.username()))
                .thenReturn(false);

        when(memberRepository.saveAndFlush(any(Member.class)))
                .thenAnswer(invocation -> {

                    Member member = invocation.getArgument(0);

                    // DB에서 자동 생성되는 회원 번호 설정
                    ReflectionTestUtils.setField(member, "id", 1L);

                    return member;
                });
    }

    /**
     * 1. BCrypt 비밀번호 해싱 검증
     */
    @Test
    @DisplayName("[API-001] 회원가입하면 비밀번호가 BCrypt로 암호화되어 저장된다 (평문 저장 안 됨)")
    void signupPasswordEncoding() {

        // ===== Given =====

        AuthDto.SignupRequest request = createSignupRequest();

        BCryptPasswordEncoder realPasswordEncoder =
                new BCryptPasswordEncoder();

        mockSuccessfulSignup(request);

        // 실제 BCrypt 해싱을 수행하도록 설정
        when(passwordEncoder.encode(request.password()))
                .thenAnswer(invocation ->
                        realPasswordEncoder.encode(
                                invocation.getArgument(0)
                        ));

        // ===== When =====

        authService.signup(request);

        // ===== Then =====

        ArgumentCaptor<Member> memberCaptor =
                ArgumentCaptor.forClass(Member.class);

        verify(memberRepository).saveAndFlush(memberCaptor.capture());

        Member savedMember = memberCaptor.getValue();

        // 원본 비밀번호가 그대로 저장되지 않았는지 확인
        assertNotEquals(
                request.password(),
                savedMember.getPassword()
        );

        // 실제 BCrypt 해시인지 확인
        assertTrue(
                realPasswordEncoder.matches(
                        request.password(),
                        savedMember.getPassword()
                )
        );

        verify(passwordEncoder).encode(request.password());
    }

    /**
     * 2. 신규 회원 기본값 검증
     */
    @Test
    @DisplayName("[API-001] 가입한 회원의 기본값은 role USER, status ACTIVE, writerApplyStatus NONE이다")
    void signupDefaultMemberValues() {

        // ===== Given =====

        AuthDto.SignupRequest request = createSignupRequest();

        mockSuccessfulSignup(request);

        when(passwordEncoder.encode(request.password()))
                .thenReturn("encodedPassword");

        // ===== When =====

        authService.signup(request);

        // ===== Then =====

        ArgumentCaptor<Member> memberCaptor =
                ArgumentCaptor.forClass(Member.class);

        verify(memberRepository).saveAndFlush(memberCaptor.capture());

        Member savedMember = memberCaptor.getValue();

        // 기본 회원 권한
        assertEquals(MemberRole.USER, savedMember.getRole());

        // 기본 회원 상태
        assertEquals(MemberStatus.ACTIVE, savedMember.getStatus());

        // 기본 작가 신청 상태
        assertEquals(
                WriterApplyStatus.NONE,
                savedMember.getWriterApplyStatus()
        );

        // 추가 회원 정보 검증
        assertEquals(request.email(), savedMember.getEmail());
        assertEquals(request.username(), savedMember.getUsername());
        assertEquals(request.nickname(), savedMember.getNickname());

        // 가입 직후 로그인 및 탈퇴 시간은 null
        assertNull(savedMember.getLastLoginAt());
        assertNull(savedMember.getWithdrawnAt());
    }

    /**
     * 3. 정상 회원가입 응답 검증
     */
    @Test
    @DisplayName("[API-001] 가입에 성공하면 memberId와 username을 반환한다")
    void signupSuccess() {

        // ===== Given =====

        AuthDto.SignupRequest request = createSignupRequest();

        mockSuccessfulSignup(request);

        when(passwordEncoder.encode(request.password()))
                .thenReturn("encodedPassword");

        // ===== When =====

        AuthDto.SignupResponse response =
                authService.signup(request);

        // ===== Then =====

        assertEquals(1L, response.memberId());
        assertEquals(request.username(), response.username());

        // 회원가입 과정에서 필요한 메서드 호출 검증
        verify(memberRepository).existsByEmail(request.email());
        verify(memberRepository).existsByUsername(request.username());
        verify(passwordEncoder).encode(request.password());
        verify(memberRepository).saveAndFlush(any(Member.class));
    }

    /**
     * 4. 이메일 중복 예외 검증
     */
    @Test
    @DisplayName("[API-001] 이미 사용 중인 이메일이면 409 DUPLICATE_EMAIL 예외가 발생한다")
    void signupDuplicateEmail() {

        // ===== Given =====

        AuthDto.SignupRequest request = createSignupRequest();

        // 이미 가입된 이메일이라고 가정
        when(memberRepository.existsByEmail(request.email()))
                .thenReturn(true);

        // ===== When =====

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> authService.signup(request)
        );

        // ===== Then =====

        assertEquals(
                ErrorCode.DUPLICATE_EMAIL,
                exception.getErrorCode()
        );

        verify(memberRepository).existsByEmail(request.email());

        // 이메일 중복 시 이후 로직이 실행되지 않아야 한다.
        verify(memberRepository, never())
                .existsByUsername(request.username());

        verifyNoInteractions(passwordEncoder);

        verify(memberRepository, never())
                .saveAndFlush(any(Member.class));
    }

    /**
     * 5. 아이디 중복 예외 검증
     */
    @Test
    @DisplayName("[API-001] 이미 사용 중인 아이디면 409 DUPLICATE_USERNAME 예외가 발생한다")
    void signupDuplicateUsername() {

        // ===== Given =====

        AuthDto.SignupRequest request = createSignupRequest();

        // 이메일은 중복되지 않는다고 가정
        when(memberRepository.existsByEmail(request.email()))
                .thenReturn(false);

        // 아이디는 이미 존재한다고 가정
        when(memberRepository.existsByUsername(request.username()))
                .thenReturn(true);

        // ===== When =====

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> authService.signup(request)
        );

        // ===== Then =====

        assertEquals(
                ErrorCode.DUPLICATE_USERNAME,
                exception.getErrorCode()
        );

        verify(memberRepository).existsByEmail(request.email());
        verify(memberRepository).existsByUsername(request.username());

        verifyNoInteractions(passwordEncoder);

        verify(memberRepository, never())
                .saveAndFlush(any(Member.class));
    }

    /**
     * 6. 이메일 및 아이디 중복 시 회원 저장 방지 검증
     */
    @Test
    @DisplayName("[API-001] 이메일·아이디가 중복이면 회원이 저장되지 않는다")
    void signupDuplicateMemberNotSaved() {

        // ===== Given =====

        AuthDto.SignupRequest emailRequest =
                new AuthDto.SignupRequest(
                        "duplicate@devlog.com",
                        "Test1234!",
                        "newuser",
                        "이메일중복"
                );

        AuthDto.SignupRequest usernameRequest =
                new AuthDto.SignupRequest(
                        "newuser@devlog.com",
                        "Test1234!",
                        "duplicateuser",
                        "아이디중복"
                );

        // 첫 번째 상황: 이메일 중복
        when(memberRepository.existsByEmail(emailRequest.email()))
                .thenReturn(true);

        // 두 번째 상황: 이메일 중복 없음, 아이디 중복
        when(memberRepository.existsByEmail(usernameRequest.email()))
                .thenReturn(false);

        when(memberRepository.existsByUsername(usernameRequest.username()))
                .thenReturn(true);

        // ===== When =====

        // 이메일 중복 회원가입 시도
        BusinessException emailException = assertThrows(
                BusinessException.class,
                () -> authService.signup(emailRequest)
        );

        // 아이디 중복 회원가입 시도
        BusinessException usernameException = assertThrows(
                BusinessException.class,
                () -> authService.signup(usernameRequest)
        );

        // ===== Then =====

        assertEquals(
                ErrorCode.DUPLICATE_EMAIL,
                emailException.getErrorCode()
        );

        assertEquals(
                ErrorCode.DUPLICATE_USERNAME,
                usernameException.getErrorCode()
        );

        // 두 상황 모두 비밀번호 암호화가 실행되지 않아야 한다.
        verifyNoInteractions(passwordEncoder);

        // 두 상황 모두 회원 정보가 저장되지 않아야 한다.
        verify(memberRepository, never())
                .saveAndFlush(any(Member.class));
    }
}