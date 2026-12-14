package com.ptech.devlog.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.member.dto.MemberDto;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.repository.MemberRepository;

/**
 * [API-013] 비밀번호 변경 Service 단위 테스트
 */
@ExtendWith(MockitoExtension.class)
class PasswordChangeServiceTest {

    @Mock
    private MemberRepository memberRepository;

    // 실제 BCrypt 암호화 객체 사용
    @Spy
    private PasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    @InjectMocks
    private MemberService memberService;

    private Member member;

    private static final Long MEMBER_ID = 1L;

    private static final String CURRENT_PASSWORD =
            "Test1234!";

    private static final String NEW_PASSWORD =
            "Change1234!";

    private static final String WRONG_PASSWORD =
            "Wrong1234!";

    /**
     * 각 테스트 실행 전 공통 테스트 회원 생성
     */
    @BeforeEach
    void setUp() {

        member = Member.builder()
                .email("passwordtest@devlog.com")
                .password(passwordEncoder.encode(CURRENT_PASSWORD))
                .username("passwordtest")
                .nickname("테스트회원")
                .build();

        // 테스트 회원 ID 설정
        ReflectionTestUtils.setField(
                member, "id", MEMBER_ID);

        // Repository에서 테스트 회원 반환
        when(memberRepository.findById(MEMBER_ID))
                .thenReturn(Optional.of(member));
    }

    /**
     * [API-013] 정상 비밀번호 변경
     */
    @Test
    @DisplayName("[API-013] 현재 비밀번호가 맞으면 새 비밀번호가 BCrypt로 암호화되어 저장된다")
    void changePassword_success() {

        // Given
        String originalEncodedPassword =
                member.getPassword();

        MemberDto.PasswordChangeRequest request =
                new MemberDto.PasswordChangeRequest(
                        CURRENT_PASSWORD,
                        NEW_PASSWORD
                );

        // When
        memberService.changePassword(
                MEMBER_ID, request);

        // Then
        String changedPassword =
                member.getPassword();

        // 기존 암호화 비밀번호와 달라졌는지 확인
        assertThat(changedPassword)
                .isNotEqualTo(originalEncodedPassword);

        // 평문 비밀번호가 저장되지 않았는지 확인
        assertThat(changedPassword)
                .isNotEqualTo(NEW_PASSWORD);

        // BCrypt 형식 확인
        assertThat(changedPassword)
                .startsWith("$2a$");

        // 새 비밀번호가 일치하는지 확인
        assertThat(passwordEncoder.matches(
                NEW_PASSWORD, changedPassword))
                .isTrue();

        // 기존 비밀번호는 일치하지 않아야 함
        assertThat(passwordEncoder.matches(
                CURRENT_PASSWORD, changedPassword))
                .isFalse();

        verify(memberRepository).findById(MEMBER_ID);
    }

    /**
     * [API-013] 현재 비밀번호 불일치 예외
     */
    @Test
    @DisplayName("[API-013] 현재 비밀번호가 틀리면 400 INVALID_INPUT 예외가 발생한다")
    void changePassword_wrongCurrentPassword_throwsException() {

        // Given
        MemberDto.PasswordChangeRequest request =
                new MemberDto.PasswordChangeRequest(
                        WRONG_PASSWORD,
                        NEW_PASSWORD
                );

        // When & Then
        assertThatThrownBy(() ->
                memberService.changePassword(
                        MEMBER_ID, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(exception -> {

                    BusinessException businessException =
                            (BusinessException) exception;

                    assertThat(businessException.getErrorCode())
                            .isEqualTo(ErrorCode.INVALID_INPUT);

                    assertThat(businessException.getErrorCode()
                            .getStatus().value())
                            .isEqualTo(400);
                });

        verify(memberRepository).findById(MEMBER_ID);
    }

    /**
     * [API-013] 현재 비밀번호 불일치 시 기존 비밀번호 유지
     */
    @Test
    @DisplayName("[API-013] 현재 비밀번호가 틀리면 비밀번호가 바뀌지 않는다")
    void changePassword_wrongCurrentPassword_preservesPassword() {

        // Given
        String originalEncodedPassword =
                member.getPassword();

        MemberDto.PasswordChangeRequest request =
                new MemberDto.PasswordChangeRequest(
                        WRONG_PASSWORD,
                        NEW_PASSWORD
                );

        // When
        assertThatThrownBy(() ->
                memberService.changePassword(
                        MEMBER_ID, request))
                .isInstanceOf(BusinessException.class);

        // Then: 기존 암호화 비밀번호 유지 확인
        assertThat(member.getPassword())
                .isEqualTo(originalEncodedPassword);

        // 기존 비밀번호가 여전히 일치하는지 확인
        assertThat(passwordEncoder.matches(
                CURRENT_PASSWORD, member.getPassword()))
                .isTrue();

        // 새 비밀번호로 변경되지 않았는지 확인
        assertThat(passwordEncoder.matches(
                NEW_PASSWORD, member.getPassword()))
                .isFalse();

        verify(memberRepository).findById(MEMBER_ID);
    }
}