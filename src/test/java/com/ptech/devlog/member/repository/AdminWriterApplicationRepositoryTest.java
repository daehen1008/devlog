package com.ptech.devlog.member.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;

import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.WriterApplyStatus;

import jakarta.persistence.EntityManager;

/**
 * MemberRepository 슬라이스 테스트 (@DataJpaTest) - 작성자 신청 상태별 조회 (API-404)
 * - JPA 계층(엔티티, Repository, DB 연결)만 띄워서 실제 쿼리를 검증
 * - replace = NONE : 내장 DB(H2)로 바꾸지 않고 로컬 MySQL을 그대로 사용
 * - 테스트마다 끝나면 자동 롤백 → DB에 데이터가 남지 않음
 * - DB에 원래 있던 신청자가 섞일 수 있으니 전체 개수는 비교하지 않음
 */
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class AdminWriterApplicationRepositoryTest {

    @Autowired
    MemberRepository memberRepository;

    @Autowired
    EntityManager em;

    @Test
    @DisplayName("[API-404] 신청 상태가 PENDING인 회원만 조회한다")
    void findByWriterApplyStatus_pending_onlyPending() {
        // given (신청 안 한 회원, 승인된 회원, 대기 중인 회원 2명)
        Member none = createMember("none@rpt.test", "rptnone", "미신청rpt");
        Member approved = createMember("approved@rpt.test", "rptapproved", "승인rpt");
        approved.applyWriter("작가 신청");
        approved.approveWriter();
        memberRepository.saveAll(List.of(none, approved));

        savePendingMember("rptapply1", LocalDateTime.of(2099, 1, 1, 9, 0));
        savePendingMember("rptapply2", LocalDateTime.of(2099, 1, 2, 9, 0));
        em.flush();
        em.clear();

        // when
        Page<Member> result = memberRepository.findByWriterApplyStatus(
                WriterApplyStatus.PENDING, latestApplied());

        // then
        assertThat(result.getContent())
                .allMatch(m -> m.getWriterApplyStatus() == WriterApplyStatus.PENDING);
        assertThat(result.getContent())
                .extracting(Member::getUsername)
                .contains("rptapply1", "rptapply2")
                .doesNotContain("rptnone", "rptapproved");
    }

    @Test
    @DisplayName("[API-404] 최근에 신청한 회원이 먼저 나온다")
    void findByWriterApplyStatus_sortByAppliedAt_latestFirst() {
        // given (먼저 저장한 회원이 더 최근에 신청 → 저장 순서가 아니라 신청일로 정렬되는지 확인)
        savePendingMember("rptnewer", LocalDateTime.of(2099, 1, 2, 9, 0));
        savePendingMember("rptolder", LocalDateTime.of(2099, 1, 1, 9, 0));
        em.flush();
        em.clear();

        // when
        Page<Member> result = memberRepository.findByWriterApplyStatus(
                WriterApplyStatus.PENDING, latestApplied());

        // then
        assertThat(result.getContent())
                .extracting(Member::getUsername)
                .startsWith("rptnewer", "rptolder");
    }

    // ===================================================
    // 테스트 도우미 메서드
    // ===================================================

    /** 신청일 최신순 첫 페이지 (서비스와 같은 정렬) */
    private Pageable latestApplied() {
        return PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "writerAppliedAt", "id"));
    }

    /**
     * 승인 대기(PENDING) 회원 저장
     * - 신청일은 applyWriter()에서 현재 시각으로 들어가므로, 원하는 날짜로 바꿔서 저장
     * - 2099년을 쓰면 DB에 원래 있던 신청자보다 항상 앞에 나옴
     */
    private void savePendingMember(String username, LocalDateTime appliedAt) {
        Member member = createMember(username + "@rpt.test", username, username);
        member.applyWriter("작가 신청");
        ReflectionTestUtils.setField(member, "writerAppliedAt", appliedAt);
        memberRepository.save(member);
    }

    private Member createMember(String email, String username, String nickname) {
        return Member.builder()
                .email(email)
                .password("encoded-password")
                .username(username)
                .nickname(nickname)
                .build();
    }
}
