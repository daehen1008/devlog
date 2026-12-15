package com.ptech.devlog.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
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
import com.ptech.devlog.member.entity.MemberStatus;
import com.ptech.devlog.member.repository.MemberRepository;

/**
 * [API-014] 회원 탈퇴 Service 단위 테스트
 *
 * - 회원 탈퇴 상태 및 시간 기록 검증
 * - 소프트 삭제 처리 검증
 * - 비밀번호 불일치 시 탈퇴 방지 검증
 */
@ExtendWith(MockitoExtension.class)
class WithdrawServiceTest {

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

    private static final String CORRECT_PASSWORD =
            "Test1234!";

    private static final String WRONG_PASSWORD =
            "Wrong1234!";

    /**
     * 각 테스트 실행 전 공통 테스트 회원 생성
     */
    @BeforeEach
    void setUp() {

        member = Member.builder()
                .email("withdrawtest@devlog.com")
                .password(passwordEncoder.encode(CORRECT_PASSWORD))
                .username("withdrawtest")
                .nickname("탈퇴테스트회원")
                .build();

        // 테스트 회원 ID 설정
        ReflectionTestUtils.setField(
                member, "id", MEMBER_ID);

        // Repository에서 테스트 회원 반환
        when(memberRepository.findById(MEMBER_ID))
                .thenReturn(Optional.of(member));
    }

    /**
     * [API-014] 정상 회원 탈퇴
     */
    @Test
    @DisplayName("[API-014] 비밀번호가 맞으면 상태가 WITHDRAWN이 되고 withdrawnAt이 기록된다")
    void withdraw_success() {

        // Given
        MemberDto.WithdrawRequest request =
                new MemberDto.WithdrawRequest(
                        CORRECT_PASSWORD);

        // 탈퇴 전 회원 상태 확인
        assertThat(member.getStatus())
                .isEqualTo(MemberStatus.ACTIVE);

        assertThat(member.getWithdrawnAt())
                .isNull();

        LocalDateTime beforeWithdraw =
                LocalDateTime.now();

        // When
        memberService.withdraw(MEMBER_ID, request);

        LocalDateTime afterWithdraw =
                LocalDateTime.now();

        // Then: 회원 상태 변경 확인
        assertThat(member.getStatus())
                .isEqualTo(MemberStatus.WITHDRAWN);

        // 탈퇴 시간 기록 확인
        assertThat(member.getWithdrawnAt())
                .isNotNull()
                .isBetween(
                        beforeWithdraw,
                        afterWithdraw);

        // 탈퇴 여부 확인
        assertThat(member.isWithdrawn())
                .isTrue();

        verify(memberRepository).findById(MEMBER_ID);
    }

    /**
     * [API-014] 소프트 삭제 처리
     */
    @Test
    @DisplayName("[API-014] 탈퇴해도 회원 행은 삭제되지 않는다 (소프트 삭제)")
    void withdraw_softDelete() {

        // Given: 기존 회원 정보 저장
        Long originalId = member.getId();

        String originalEmail = member.getEmail();
        String originalUsername = member.getUsername();
        String originalNickname = member.getNickname();
        String originalPassword = member.getPassword();

        MemberDto.WithdrawRequest request =
                new MemberDto.WithdrawRequest(
                        CORRECT_PASSWORD);

        // When
        memberService.withdraw(MEMBER_ID, request);

        // Then: 회원 탈퇴 상태 확인
        assertThat(member.getStatus())
                .isEqualTo(MemberStatus.WITHDRAWN);

        assertThat(member.getWithdrawnAt())
                .isNotNull();

        // 기존 회원 정보 유지 확인
        assertThat(member.getId())
                .isEqualTo(originalId);

        assertThat(member.getEmail())
                .isEqualTo(originalEmail);

        assertThat(member.getUsername())
                .isEqualTo(originalUsername);

        assertThat(member.getNickname())
                .isEqualTo(originalNickname);

        assertThat(member.getPassword())
                .isEqualTo(originalPassword);

        // 회원 조회 메서드 호출 확인
        verify(memberRepository).findById(MEMBER_ID);

        // 회원 조회 외에 삭제 등 다른 Repository 호출이
        // 발생하지 않았는지 확인
        verifyNoMoreInteractions(memberRepository);
    }

    /**
     * [API-014] 비밀번호 불일치 시 탈퇴 방지
     */
    @Test
    @DisplayName("[API-014] 비밀번호가 틀리면 400 INVALID_INPUT 예외가 발생하고 탈퇴되지 않는다")
    void withdraw_wrongPassword_throwsException() {

        // Given
        String originalPassword = member.getPassword();

        MemberDto.WithdrawRequest request =
                new MemberDto.WithdrawRequest(
                        WRONG_PASSWORD);

        // When & Then: 예외 발생 확인
        assertThatThrownBy(() ->
                memberService.withdraw(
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

        // 회원 상태가 ACTIVE로 유지되는지 확인
        assertThat(member.getStatus())
                .isEqualTo(MemberStatus.ACTIVE);

        // 탈퇴 시간이 기록되지 않았는지 확인
        assertThat(member.getWithdrawnAt())
                .isNull();

        // 탈퇴되지 않았는지 확인
        assertThat(member.isWithdrawn())
                .isFalse();

        // 기존 비밀번호 유지 확인
        assertThat(member.getPassword())
                .isEqualTo(originalPassword);

        verify(memberRepository).findById(MEMBER_ID);

        // 추가 Repository 호출 방지 확인
        verifyNoMoreInteractions(memberRepository);
    }
}