package com.ptech.devlog.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.global.security.JwtProvider;
import com.ptech.devlog.member.dto.AuthDto;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberRole;
import com.ptech.devlog.member.entity.MemberStatus;
import com.ptech.devlog.member.repository.MemberRepository;

/**
 * [API-002] 로그인 단위 테스트
 *
 * 실제 DB와 JWT 발급 기능을 사용하지 않고
 * Mockito를 이용하여 AuthService의 로그인 로직을 검증한다.
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    // 회원 조회를 담당하는 가짜 Repository
    @Mock
    private MemberRepository memberRepository;

    // 비밀번호 검증을 담당하는 가짜 객체
    @Mock
    private PasswordEncoder passwordEncoder;

    // JWT 발급을 담당하는 가짜 객체
    @Mock
    private JwtProvider jwtProvider;

    // 실제 테스트 대상
    // 위에서 생성한 Mock 객체들을 자동으로 주입한다.
    @InjectMocks
    private AuthService authService;

    // 테스트에서 공통으로 사용하는 가상 회원 정보
    private static final Long MEMBER_ID = 1L;
    private static final String EMAIL = "test@devlog.com";
    private static final String PASSWORD = "Test1234!";
    private static final String ENCODED_PASSWORD = "encoded-password";
    private static final String USERNAME = "testuser";
    private static final String NICKNAME = "테스트회원";
    private static final String ACCESS_TOKEN = "test-access-token";

    /**
     * 테스트용 회원 객체 생성
     * 전달받은 회원 상태에 따라 가짜 회원을 생성한다.
     */
    private Member createMockMember(MemberStatus status) {

        Member member = mock(Member.class);

        given(member.getPassword())
                .willReturn(ENCODED_PASSWORD);

        given(member.getStatus())
                .willReturn(status);

        return member;
    }

    @Test
    @DisplayName("[API-002] 정상 회원이 로그인하면 토큰과 회원 정보를 반환한다")
    void login_정상회원_로그인성공() {

        // given
        AuthDto.LoginRequest request =
                new AuthDto.LoginRequest(EMAIL, PASSWORD);

        Member member = createMockMember(MemberStatus.ACTIVE);

        given(member.getId()).willReturn(MEMBER_ID);
        given(member.getUsername()).willReturn(USERNAME);
        given(member.getNickname()).willReturn(NICKNAME);
        given(member.getRole()).willReturn(MemberRole.USER);

        given(memberRepository.findByEmail(EMAIL))
                .willReturn(Optional.of(member));

        given(passwordEncoder.matches(PASSWORD, ENCODED_PASSWORD))
                .willReturn(true);

        given(jwtProvider.generateToken(MEMBER_ID, MemberRole.USER))
                .willReturn(ACCESS_TOKEN);

        given(jwtProvider.getExpiresIn())
                .willReturn(3600L);

        // when
        AuthDto.LoginResponse response = authService.login(request);

        // then
        assertThat(response.accessToken()).isEqualTo(ACCESS_TOKEN);
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresIn()).isEqualTo(3600L);

        assertThat(response.member().memberId()).isEqualTo(MEMBER_ID);
        assertThat(response.member().username()).isEqualTo(USERNAME);
        assertThat(response.member().nickname()).isEqualTo(NICKNAME);
        assertThat(response.member().role()).isEqualTo(MemberRole.USER);

        // 마지막 로그인 시간 갱신 메서드 호출 확인
        then(member).should().updateLastLoginAt();

        // JWT 발급 메서드 호출 확인
        then(jwtProvider).should()
                .generateToken(MEMBER_ID, MemberRole.USER);
    }

    @Test
    @DisplayName("[API-002] 존재하지 않는 이메일로 로그인하면 LOGIN_FAILED 예외가 발생한다")
    void login_존재하지않는이메일_로그인실패() {

        // given
        AuthDto.LoginRequest request =
                new AuthDto.LoginRequest(EMAIL, PASSWORD);

        given(memberRepository.findByEmail(EMAIL))
                .willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.LOGIN_FAILED);

        // 회원이 없으면 비밀번호 검증 및 JWT 발급을 하지 않는다.
        then(passwordEncoder).shouldHaveNoInteractions();
        then(jwtProvider).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("[API-002] 비밀번호가 일치하지 않으면 LOGIN_FAILED 예외가 발생한다")
    void login_비밀번호불일치_로그인실패() {

        // given
        AuthDto.LoginRequest request =
                new AuthDto.LoginRequest(EMAIL, PASSWORD);

        Member member = mock(Member.class);

        given(member.getPassword())
                .willReturn(ENCODED_PASSWORD);

        given(memberRepository.findByEmail(EMAIL))
                .willReturn(Optional.of(member));

        given(passwordEncoder.matches(PASSWORD, ENCODED_PASSWORD))
                .willReturn(false);

        // when & then
        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.LOGIN_FAILED);

        // 로그인 실패 시 마지막 로그인 시간을 변경하지 않는다.
        then(member).should(never()).updateLastLoginAt();

        // JWT를 발급하지 않는다.
        then(jwtProvider).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("[API-002] 정지 회원이 로그인하면 ACCOUNT_SUSPENDED 예외가 발생한다")
    void login_정지회원_로그인실패() {

        // given
        AuthDto.LoginRequest request =
                new AuthDto.LoginRequest(EMAIL, PASSWORD);

        Member member = createMockMember(MemberStatus.SUSPENDED);

        given(memberRepository.findByEmail(EMAIL))
                .willReturn(Optional.of(member));

        // 정확한 비밀번호를 입력한 상황
        given(passwordEncoder.matches(PASSWORD, ENCODED_PASSWORD))
                .willReturn(true);

        // when & then
        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ACCOUNT_SUSPENDED);

        then(member).should(never()).updateLastLoginAt();
        then(jwtProvider).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("[API-002] 탈퇴 회원이 로그인하면 LOGIN_FAILED 예외가 발생한다")
    void login_탈퇴회원_로그인실패() {

        // given
        AuthDto.LoginRequest request =
                new AuthDto.LoginRequest(EMAIL, PASSWORD);

        Member member = createMockMember(MemberStatus.WITHDRAWN);

        given(memberRepository.findByEmail(EMAIL))
                .willReturn(Optional.of(member));

        // 비밀번호가 정확해도 탈퇴 회원은 로그인할 수 없다.
        given(passwordEncoder.matches(PASSWORD, ENCODED_PASSWORD))
                .willReturn(true);

        // when & then
        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.LOGIN_FAILED);

        then(member).should(never()).updateLastLoginAt();
        then(jwtProvider).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("[API-002] 정상 로그인에 성공하면 lastLoginAt이 갱신된다")
    void login_정상회원_마지막로그인시간갱신() {

        // given
        AuthDto.LoginRequest request =
                new AuthDto.LoginRequest(EMAIL, PASSWORD);

        // 실제 Member 객체를 생성하여 시간 변경을 검증한다.
        Member member = Member.builder()
                .email(EMAIL)
                .password(ENCODED_PASSWORD)
                .username(USERNAME)
                .nickname(NICKNAME)
                .build();

        given(memberRepository.findByEmail(EMAIL))
                .willReturn(Optional.of(member));

        given(passwordEncoder.matches(PASSWORD, ENCODED_PASSWORD))
                .willReturn(true);

        given(jwtProvider.generateToken(member.getId(), member.getRole()))
                .willReturn(ACCESS_TOKEN);

        given(jwtProvider.getExpiresIn())
                .willReturn(3600L);

        LocalDateTime beforeLogin = LocalDateTime.now();

        // when
        authService.login(request);

        // then
        LocalDateTime afterLogin = LocalDateTime.now();

        assertThat(member.getLastLoginAt())
                .isNotNull()
                .isBetween(beforeLogin, afterLogin);
    }
    
    @Test
    @DisplayName("[API-002] 로그인에 실패하면 lastLoginAt이 바뀌지 않는다")
    void login_비밀번호불일치_마지막로그인시간유지() {

        // given
        AuthDto.LoginRequest request =
                new AuthDto.LoginRequest(EMAIL, PASSWORD);

        // 실제 회원 객체 생성
        Member member = Member.builder()
                .email(EMAIL)
                .password(ENCODED_PASSWORD)
                .username(USERNAME)
                .nickname(NICKNAME)
                .build();

        // 기존 로그인 기록 생성
        member.recordLogin();

        // 로그인 실패 전 마지막 로그인 시간 저장
        LocalDateTime beforeLogin = member.getLastLoginAt();

        given(memberRepository.findByEmail(EMAIL))
                .willReturn(Optional.of(member));

        // 비밀번호가 일치하지 않는 상황 설정
        given(passwordEncoder.matches(PASSWORD, ENCODED_PASSWORD))
                .willReturn(false);

        // when & then
        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.LOGIN_FAILED);

        // 로그인 실패 전후의 마지막 로그인 시간이 동일한지 확인
        assertThat(member.getLastLoginAt())
                .isNotNull()
                .isEqualTo(beforeLogin);

        // 로그인 실패 시 JWT가 발급되지 않는지 확인
        then(jwtProvider).shouldHaveNoInteractions();
    }

}