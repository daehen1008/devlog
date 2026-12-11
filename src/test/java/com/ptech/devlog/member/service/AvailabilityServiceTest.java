package com.ptech.devlog.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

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
import com.ptech.devlog.member.repository.MemberRepository;

/**
 * [API-003] 이메일·아이디 중복 확인 단위 테스트
 *
 * 실제 데이터베이스에 접근하지 않고
 * Mockito를 이용하여 중복 확인 서비스 로직을 검증한다.
 */
@ExtendWith(MockitoExtension.class)
class AvailabilityServiceTest {

    // 회원 조회를 담당하는 가짜 Repository
    @Mock
    private MemberRepository memberRepository;

    // AuthService 의존성 주입을 위한 Mock 객체
    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtProvider jwtProvider;

    // 실제 테스트 대상 서비스
    @InjectMocks
    private AuthService authService;

    // 테스트에서 공통으로 사용할 입력값
    private static final String EMAIL = "test@devlog.com";
    private static final String USERNAME = "testuser";


    // ==========================================
    // 1. 사용 가능한 이메일 확인
    // ==========================================

    @Test
    @DisplayName("[API-003] 사용 중이지 않은 이메일이면 available true를 반환한다")
    void availability_사용가능한이메일_true반환() {

        // given
        given(memberRepository.existsByEmail(EMAIL))
                .willReturn(false);

        // when
        AuthDto.AvailabilityResponse response =
                authService.checkAvailability(EMAIL, null);

        // then
        assertThat(response.available()).isTrue();

        // 이메일 조회 메서드 호출 확인
        then(memberRepository).should().existsByEmail(EMAIL);

        // 불필요한 Repository 호출이 없는지 확인
        then(memberRepository).shouldHaveNoMoreInteractions();
    }


    // ==========================================
    // 2. 이미 사용 중인 이메일 확인
    // ==========================================

    @Test
    @DisplayName("[API-003] 이미 사용 중인 이메일이면 available false를 반환한다")
    void availability_중복이메일_false반환() {

        // given
        given(memberRepository.existsByEmail(EMAIL))
                .willReturn(true);

        // when
        AuthDto.AvailabilityResponse response =
                authService.checkAvailability(EMAIL, null);

        // then
        assertThat(response.available()).isFalse();

        then(memberRepository).should().existsByEmail(EMAIL);
        then(memberRepository).shouldHaveNoMoreInteractions();
    }


    // ==========================================
    // 3. 사용 가능한 아이디 확인
    // ==========================================

    @Test
    @DisplayName("[API-003] 사용 중이지 않은 아이디면 available true를 반환한다")
    void availability_사용가능한아이디_true반환() {

        // given
        given(memberRepository.existsByUsername(USERNAME))
                .willReturn(false);

        // when
        AuthDto.AvailabilityResponse response =
                authService.checkAvailability(null, USERNAME);

        // then
        assertThat(response.available()).isTrue();

        then(memberRepository).should().existsByUsername(USERNAME);
        then(memberRepository).shouldHaveNoMoreInteractions();
    }


    // ==========================================
    // 4. 이미 사용 중인 아이디 확인
    // ==========================================

    @Test
    @DisplayName("[API-003] 이미 사용 중인 아이디면 available false를 반환한다")
    void availability_중복아이디_false반환() {

        // given
        given(memberRepository.existsByUsername(USERNAME))
                .willReturn(true);

        // when
        AuthDto.AvailabilityResponse response =
                authService.checkAvailability(null, USERNAME);

        // then
        assertThat(response.available()).isFalse();

        then(memberRepository).should().existsByUsername(USERNAME);
        then(memberRepository).shouldHaveNoMoreInteractions();
    }


    // ==========================================
    // 5. 이메일과 아이디가 모두 없는 경우
    // ==========================================

    @Test
    @DisplayName("[API-003] 이메일과 아이디가 둘 다 없으면 400 INVALID_INPUT 예외가 발생한다")
    void availability_입력값없음_예외발생() {

        // when & then
        assertThatThrownBy(() ->
                authService.checkAvailability(null, null))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);

        // 잘못된 요청에서는 DB 조회를 하지 않는다.
        then(memberRepository).shouldHaveNoInteractions();
    }


    // ==========================================
    // 6. 이메일과 아이디를 동시에 전달한 경우
    // ==========================================

    @Test
    @DisplayName("[API-003] 이메일과 아이디가 둘 다 있으면 INVALID_INPUT 예외가 발생한다")
    void availability_두입력값존재_예외발생() {

        // when & then
        assertThatThrownBy(() ->
                authService.checkAvailability(EMAIL, USERNAME))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);

        then(memberRepository).shouldHaveNoInteractions();
    }


    // ==========================================
    // 7. 빈 문자열을 전달한 경우
    // ==========================================

    @Test
    @DisplayName("[API-003] 빈 문자열을 전달하면 INVALID_INPUT 예외가 발생한다")
    void availability_빈문자열_예외발생() {

        // when & then
        assertThatThrownBy(() ->
                authService.checkAvailability("", null))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);

        then(memberRepository).shouldHaveNoInteractions();
    }


    // ==========================================
    // 8. 공백 문자열을 전달한 경우
    // ==========================================

    @Test
    @DisplayName("[API-003] 공백만 전달하면 INVALID_INPUT 예외가 발생한다")
    void availability_공백문자열_예외발생() {

        // when & then
        assertThatThrownBy(() ->
                authService.checkAvailability("   ", null))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);

        then(memberRepository).shouldHaveNoInteractions();
    }

}