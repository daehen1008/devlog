
package com.ptech.devlog.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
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
import com.ptech.devlog.member.dto.MemberDto;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberRole;
import com.ptech.devlog.member.entity.WriterApplyStatus;
import com.ptech.devlog.member.repository.MemberRepository;
import com.ptech.devlog.post.Repository.PostRepository;

@ExtendWith(MockitoExtension.class)
class WriterApplicationServiceTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private PostRepository postRepository;

    @InjectMocks
    private MemberService memberService;

    private Member member;

    private static final Long MEMBER_ID = 1L;

    @BeforeEach
    void setUp() {

        member = Member.builder()
                .email("writer_apply_test@devlog.com")
                .password("encodedPassword")
                .username("writer_apply_test")
                .nickname("신청테스트")
                .build();

        ReflectionTestUtils.setField(
                member, "id", MEMBER_ID);
    }

    @Test
    @DisplayName("[API-015] 신청에 성공하면 status PENDING을 반환한다")
    void applyWriter_success() {

        // given
        String reason = "개발 지식과 경험을 공유하고 싶습니다.";

        MemberDto.WriterApplyRequest request =
                new MemberDto.WriterApplyRequest(reason);

        when(memberRepository.findById(MEMBER_ID))
                .thenReturn(Optional.of(member));

        LocalDateTime before = LocalDateTime.now();

        // when
        MemberDto.WriterApplyResponse response =
                memberService.applyWriter(MEMBER_ID, request);

        LocalDateTime after = LocalDateTime.now();

        // then
        assertThat(response.status())
                .isEqualTo(WriterApplyStatus.PENDING);

        assertThat(member.getWriterApplyStatus())
                .isEqualTo(WriterApplyStatus.PENDING);

        assertThat(member.getWriterApplyReason())
                .isEqualTo(reason);

        assertThat(member.getWriterAppliedAt())
                .isNotNull()
                .isBetween(before, after);

        assertThat(member.getRole())
                .isEqualTo(MemberRole.USER);

        verify(memberRepository).findById(MEMBER_ID);
    }

    @Test
    @DisplayName("[API-015] 이미 대기 중인 신청이 있으면 409 ALREADY_APPLIED 예외가 발생한다")
    void applyWriter_alreadyApplied() {

        // given
        String originalReason = "최초 작성자 신청입니다.";

        member.applyWriter(originalReason);

        LocalDateTime originalAppliedAt =
                member.getWriterAppliedAt();

        MemberDto.WriterApplyRequest request =
                new MemberDto.WriterApplyRequest(
                        "중복 작성자 신청입니다.");

        when(memberRepository.findById(MEMBER_ID))
                .thenReturn(Optional.of(member));

        // when & then
        assertThatThrownBy(() ->
                memberService.applyWriter(MEMBER_ID, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(exception ->
                        assertThat(
                                ((BusinessException) exception)
                                        .getErrorCode())
                                .isEqualTo(ErrorCode.ALREADY_APPLIED));

        // 기존 신청 정보 유지 확인
        assertThat(member.getWriterApplyStatus())
                .isEqualTo(WriterApplyStatus.PENDING);

        assertThat(member.getWriterApplyReason())
                .isEqualTo(originalReason);

        assertThat(member.getWriterAppliedAt())
                .isEqualTo(originalAppliedAt);
    }

    @Test
    @DisplayName("[API-015] WRITER가 신청하면 403 FORBIDDEN 예외가 발생한다")
    void applyWriter_writerForbidden() {

        // given
        member.applyWriter("최초 작성자 신청입니다.");
        member.approveWriter();

        assertThat(member.getRole())
                .isEqualTo(MemberRole.WRITER);

        MemberDto.WriterApplyRequest request =
                new MemberDto.WriterApplyRequest(
                        "작성자 재신청입니다.");

        when(memberRepository.findById(MEMBER_ID))
                .thenReturn(Optional.of(member));

        // when & then
        assertThatThrownBy(() ->
                memberService.applyWriter(MEMBER_ID, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(exception ->
                        assertThat(
                                ((BusinessException) exception)
                                        .getErrorCode())
                                .isEqualTo(ErrorCode.FORBIDDEN));

        assertThat(member.getWriterApplyStatus())
                .isEqualTo(WriterApplyStatus.APPROVED);

        assertThat(member.getRole())
                .isEqualTo(MemberRole.WRITER);
    }

    @Test
    @DisplayName("[API-015] ADMIN이 신청하면 403 FORBIDDEN 예외가 발생한다")
    void applyWriter_adminForbidden() {

        // given
        ReflectionTestUtils.setField(
                member, "role", MemberRole.ADMIN);

        MemberDto.WriterApplyRequest request =
                new MemberDto.WriterApplyRequest(
                        "관리자 작성자 신청입니다.");

        when(memberRepository.findById(MEMBER_ID))
                .thenReturn(Optional.of(member));

        // when & then
        assertThatThrownBy(() ->
                memberService.applyWriter(MEMBER_ID, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(exception ->
                        assertThat(
                                ((BusinessException) exception)
                                        .getErrorCode())
                                .isEqualTo(ErrorCode.FORBIDDEN));

        assertThat(member.getRole())
                .isEqualTo(MemberRole.ADMIN);

        assertThat(member.getWriterApplyStatus())
                .isEqualTo(WriterApplyStatus.NONE);

        assertThat(member.getWriterApplyReason())
                .isNull();

        assertThat(member.getWriterAppliedAt())
                .isNull();
    }
}
