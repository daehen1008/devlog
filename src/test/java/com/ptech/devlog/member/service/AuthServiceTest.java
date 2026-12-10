package com.ptech.devlog.member.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.global.security.JwtProvider;
import com.ptech.devlog.member.dto.AuthDto;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberRole;
import com.ptech.devlog.member.repository.MemberRepository;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import com.ptech.devlog.member.entity.MemberStatus;
import com.ptech.devlog.member.entity.WriterApplyStatus;

/**
 * 회원가입 및 로그인 서비스 단위 테스트
 *
 * 실제 데이터베이스에 연결하지 않고
 * Mockito를 이용하여 서비스 로직을 검증한다.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    // 실제 Repository 대신 사용할 가상 객체
    @Mock
    private MemberRepository memberRepository;

    // 비밀번호 암호화 처리를 위한 가상 객체
    @Mock
    private PasswordEncoder passwordEncoder;

    // JWT 처리를 위한 가상 객체
    @Mock
    private JwtProvider jwtProvider;

    // 위의 가상 객체들을 주입받는 실제 테스트 대상
    @InjectMocks
    private AuthService authService;

    /**
     * [API-001] 정상 회원가입 테스트
     */
    @Test
    @DisplayName("정상적인 회원가입 요청 시 회원 번호와 아이디를 반환한다")
    void signupSuccess() {

        // ===== Given: 테스트에 필요한 데이터 준비 =====

        AuthDto.SignupRequest request =
                new AuthDto.SignupRequest(
                        "test@devlog.com",
                        "Test1234!",
                        "testuser",
                        "테스트회원"
                );

        // 이메일 중복이 없다고 가정
        when(memberRepository.existsByEmail(request.email()))
                .thenReturn(false);

        // 아이디 중복이 없다고 가정
        when(memberRepository.existsByUsername(request.username()))
                .thenReturn(false);

        // 비밀번호 암호화 결과 설정
        when(passwordEncoder.encode(request.password()))
                .thenReturn("encodedPassword");

        // 실제 DB 저장 동작을 흉내 낸다.
        when(memberRepository.save(any(Member.class)))
                .thenAnswer(invocation -> {

                    Member member = invocation.getArgument(0);

                    // DB에서 자동 생성되는 회원 번호를 대신 설정
                    ReflectionTestUtils.setField(member, "id", 1L);

                    return member;
                });

        // ===== When: 실제 회원가입 메서드 실행 =====

        AuthDto.SignupResponse response =
                authService.signup(request);

        // ===== Then: 실행 결과 검증 =====

        // 회원 번호가 올바르게 반환되었는지 확인
        assertEquals(1L, response.memberId());

        // 아이디가 올바르게 반환되었는지 확인
        assertEquals("testuser", response.username());

        // 이메일 중복 확인 메서드 호출 검증
        verify(memberRepository).existsByEmail(request.email());

        // 아이디 중복 확인 메서드 호출 검증
        verify(memberRepository).existsByUsername(request.username());

        // 비밀번호 암호화 메서드 호출 검증
        verify(passwordEncoder).encode(request.password());

        // 회원 저장 메서드 호출 검증
        verify(memberRepository).save(any(Member.class));
    }
    
    /**
     * [API-001] 이메일 중복 회원가입 방지 테스트
     */
    @Test
    @DisplayName("이미 가입된 이메일로 회원가입하면 예외가 발생한다")
    void signupDuplicateEmail() {

        // ===== Given: 테스트 데이터 준비 =====

        AuthDto.SignupRequest request =
                new AuthDto.SignupRequest(
                        "duplicate@devlog.com",
                        "Test1234!",
                        "newuser",
                        "중복테스트"
                );

        // 이미 존재하는 이메일이라고 가정
        when(memberRepository.existsByEmail(request.email()))
                .thenReturn(true);

        // ===== When: 회원가입 실행 및 예외 확인 =====

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> authService.signup(request)
        );

        // ===== Then: 실행 결과 검증 =====

        // 이메일 중복 오류 코드가 반환되는지 확인
        assertEquals(
                ErrorCode.DUPLICATE_EMAIL,
                exception.getErrorCode()
        );

        // 이메일 중복 확인 메서드 호출 검증
        verify(memberRepository).existsByEmail(request.email());

        // 이메일 중복 시 아이디 중복 검사를 하지 않는지 확인
        verify(memberRepository, never())
                .existsByUsername(request.username());

        // 비밀번호 암호화가 실행되지 않는지 확인
        verifyNoInteractions(passwordEncoder);

        // 회원 정보가 저장되지 않는지 확인
        verify(memberRepository, never())
                .save(any(Member.class));
    }
    /**
     * [API-001] 아이디 중복 회원가입 방지 테스트
     */
    @Test
    @DisplayName("이미 사용 중인 아이디로 회원가입하면 예외가 발생한다")
    void signupDuplicateUsername() {

        // ===== Given: 테스트 데이터 준비 =====

        AuthDto.SignupRequest request =
                new AuthDto.SignupRequest(
                        "newuser@devlog.com",
                        "Test1234!",
                        "duplicateuser",
                        "중복테스트"
                );

        // 이메일은 중복되지 않는다고 가정
        when(memberRepository.existsByEmail(request.email()))
                .thenReturn(false);

        // 아이디는 이미 존재한다고 가정
        when(memberRepository.existsByUsername(request.username()))
                .thenReturn(true);

        // ===== When: 회원가입 실행 및 예외 확인 =====

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> authService.signup(request)
        );

        // ===== Then: 실행 결과 검증 =====

        // 아이디 중복 오류 코드가 반환되는지 확인
        assertEquals(
                ErrorCode.DUPLICATE_USERNAME,
                exception.getErrorCode()
        );

        // 이메일 중복 확인 메서드 호출 검증
        verify(memberRepository).existsByEmail(request.email());

        // 아이디 중복 확인 메서드 호출 검증
        verify(memberRepository).existsByUsername(request.username());

        // 비밀번호 암호화가 실행되지 않는지 확인
        verifyNoInteractions(passwordEncoder);

        // 회원 정보가 저장되지 않는지 확인
        verify(memberRepository, never())
                .save(any(Member.class));
    }
    /**
     * [API-001] 비밀번호 BCrypt 해싱 및 회원 정보 저장 검증
     */
    @Test
    @DisplayName("회원가입 시 비밀번호를 해싱하고 기본 회원 정보를 저장한다")
    void signupPasswordEncodingAndMemberSave() {

        // ===== Given: 테스트 데이터 준비 =====

        AuthDto.SignupRequest request =
                new AuthDto.SignupRequest(
                        "encoding@devlog.com",
                        "Test1234!",
                        "encodinguser",
                        "암호화테스트"
                );

        // 실제 BCrypt 비밀번호 암호화 객체 생성
        BCryptPasswordEncoder realPasswordEncoder =
                new BCryptPasswordEncoder();

        // 이메일과 아이디 중복이 없다고 가정
        when(memberRepository.existsByEmail(request.email()))
                .thenReturn(false);

        when(memberRepository.existsByUsername(request.username()))
                .thenReturn(false);

        // 가상 객체가 실제 BCrypt 해싱을 수행하도록 설정
        when(passwordEncoder.encode(request.password()))
                .thenAnswer(invocation ->
                        realPasswordEncoder.encode(
                                invocation.getArgument(0)
                        ));

        // 실제 DB 저장 동작을 흉내 낸다.
        when(memberRepository.save(any(Member.class)))
                .thenAnswer(invocation -> {

                    Member member = invocation.getArgument(0);

                    // DB에서 자동 생성되는 회원 번호 설정
                    ReflectionTestUtils.setField(member, "id", 2L);

                    return member;
                });

        // ===== When: 회원가입 실행 =====

        AuthDto.SignupResponse response =
                authService.signup(request);

        // ===== Then: 저장된 회원 정보 검증 =====

        // Repository.save()에 전달된 회원 객체를 가져온다.
        ArgumentCaptor<Member> memberCaptor =
                ArgumentCaptor.forClass(Member.class);

        verify(memberRepository).save(memberCaptor.capture());

        Member savedMember = memberCaptor.getValue();

        // 이메일, 아이디, 닉네임 검증
        assertEquals(request.email(), savedMember.getEmail());
        assertEquals(request.username(), savedMember.getUsername());
        assertEquals(request.nickname(), savedMember.getNickname());

        // 원본 비밀번호가 그대로 저장되지 않았는지 확인
        assertNotEquals(
                request.password(),
                savedMember.getPassword()
        );

        // 실제 BCrypt 해시와 원본 비밀번호가 일치하는지 확인
        assertTrue(
                realPasswordEncoder.matches(
                        request.password(),
                        savedMember.getPassword()
                )
        );

        // 신규 회원의 기본 권한 검증
        assertEquals(MemberRole.USER, savedMember.getRole());

        // 신규 회원의 기본 상태 검증
        assertEquals(MemberStatus.ACTIVE, savedMember.getStatus());

        // 작가 신청 기본 상태 검증
        assertEquals(
                WriterApplyStatus.NONE,
                savedMember.getWriterApplyStatus()
        );

        // 가입 직후 마지막 로그인 시간과 탈퇴 시간 검증
        assertNull(savedMember.getLastLoginAt());
        assertNull(savedMember.getWithdrawnAt());

        // 회원가입 응답값 검증
        assertEquals(2L, response.memberId());
        assertEquals(request.username(), response.username());
    }
}