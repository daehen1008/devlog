
package com.ptech.devlog.member.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class WriterApplicationEntityTest {

    private Member member;

    @BeforeEach
    void setUp() {

        member = Member.builder()
                .email("writer_apply_test@devlog.com")
                .password("encodedPassword")
                .username("writer_apply_test")
                .nickname("신청테스트")
                .build();
    }

    @Test
    @DisplayName("[API-015] 작성자 신청하면 상태가 PENDING이 되고 사유와 신청일이 기록된다")
    void applyWriter_success() {

        // given
        String reason = "개발 지식과 경험을 공유하고 싶습니다.";

        LocalDateTime before = LocalDateTime.now();

        // when
        member.applyWriter(reason);

        LocalDateTime after = LocalDateTime.now();

        // then
        assertThat(member.getWriterApplyStatus())
                .isEqualTo(WriterApplyStatus.PENDING);

        assertThat(member.getWriterApplyReason())
                .isEqualTo(reason);

        assertThat(member.getWriterAppliedAt())
                .isNotNull()
                .isBetween(before, after);

        assertThat(member.getRole())
                .isEqualTo(MemberRole.USER);
    }

    @Test
    @DisplayName("[API-015] 승인 대기 중에 다시 신청하면 예외가 발생한다")
    void applyWriter_alreadyPending() {

        // given
        String originalReason = "최초 작성자 신청입니다.";

        member.applyWriter(originalReason);

        LocalDateTime originalAppliedAt =
                member.getWriterAppliedAt();

        // when & then
        assertThatThrownBy(() ->
                member.applyWriter("중복 신청입니다."))
                .isInstanceOf(IllegalStateException.class);

        // 기존 신청 정보 유지 확인
        assertThat(member.getWriterApplyStatus())
                .isEqualTo(WriterApplyStatus.PENDING);

        assertThat(member.getWriterApplyReason())
                .isEqualTo(originalReason);

        assertThat(member.getWriterAppliedAt())
                .isEqualTo(originalAppliedAt);
    }

    @Test
    @DisplayName("[API-015] 반려된 회원은 다시 신청할 수 있다")
    void applyWriter_afterRejected() {

        // given
        member.applyWriter("최초 작성자 신청입니다.");

        member.rejectWriter();

        assertThat(member.getWriterApplyStatus())
                .isEqualTo(WriterApplyStatus.REJECTED);

        String newReason = "신청 사유를 보완하여 다시 신청합니다.";

        LocalDateTime before = LocalDateTime.now();

        // when
        member.applyWriter(newReason);

        LocalDateTime after = LocalDateTime.now();

        // then
        assertThat(member.getWriterApplyStatus())
                .isEqualTo(WriterApplyStatus.PENDING);

        assertThat(member.getWriterApplyReason())
                .isEqualTo(newReason);

        assertThat(member.getWriterAppliedAt())
                .isNotNull()
                .isBetween(before, after);

        assertThat(member.getRole())
                .isEqualTo(MemberRole.USER);
    }
}
