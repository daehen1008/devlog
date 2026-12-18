package com.ptech.devlog.member.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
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
import com.ptech.devlog.member.entity.MemberRole;
import com.ptech.devlog.member.entity.MemberStatus;
import com.ptech.devlog.member.entity.WriterApplyStatus;

import jakarta.persistence.EntityManager;

/**
 * MemberRepository 슬라이스 테스트 (@DataJpaTest)
 * - JPA 계층(엔티티, Repository, DB 연결)만 띄워서 실제 쿼리를 검증
 * - replace = NONE : 내장 DB(H2)로 바꾸지 않고 로컬 MySQL을 그대로 사용
 * - 테스트마다 끝나면 자동 롤백 → DB에 데이터가 남지 않음
 * - 기존 개발 데이터와 섞이지 않도록 테스트 회원에만 있는 값(rptuser, onlymail, 베타rpt)으로 검색
 */
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class MemberRepositoryTest {

    @Autowired
    MemberRepository memberRepository;

    @Autowired
    EntityManager em;

    private final Pageable firstPage = PageRequest.of(0, 10);

    /**
     * 테스트 회원 3명 (아이디에 공통으로 "rptuser"가 들어감)
     * A : USER   / ACTIVE    / 이메일에만 "onlymail"
     * B : WRITER / ACTIVE    / 닉네임 "베타rpt"
     * C : USER   / SUSPENDED
     */
    @BeforeEach
    void setUp() {
        Member a = createMember("a.onlymail@rpt.test", "rptuserA", "알파rpt");

        Member b = createMember("b@rpt.test", "rptuserB", "베타rpt");
        b.applyWriter("작가 신청");
        b.approveWriter();                     // → WRITER

        Member c = createMember("c@rpt.test", "rptuserC", "감마rpt");
        c.suspend();                           // → SUSPENDED

        memberRepository.saveAll(List.of(a, b, c));
        em.flush();                            // INSERT 실행
        em.clear();                            // 1차 캐시 비우기 → 조회 시 실제 DB에서 읽음
    }

    // ===================================================
    // 검색어(keyword) : 이메일·아이디·닉네임
    // ===================================================

    @Test
    @DisplayName("[API-401] 이메일 일부로 검색할 수 있다")
    void searchForAdmin_keywordInEmail_found() {
        // when
        Page<Member> result = memberRepository.searchForAdmin("onlymail", null, null, firstPage);

        // then
        assertThat(result.getContent())
                .extracting(Member::getUsername)
                .containsExactly("rptuserA");
    }

    @Test
    @DisplayName("[API-401] 아이디 일부로 검색할 수 있다")
    void searchForAdmin_keywordInUsername_found() {
        // when
        Page<Member> result = memberRepository.searchForAdmin("rptuser", null, null, firstPage);

        // then
        assertThat(result.getContent())
                .extracting(Member::getUsername)
                .containsExactlyInAnyOrder("rptuserA", "rptuserB", "rptuserC");
    }

    @Test
    @DisplayName("[API-401] 닉네임 일부로 검색할 수 있다")
    void searchForAdmin_keywordInNickname_found() {
        // when
        Page<Member> result = memberRepository.searchForAdmin("베타rpt", null, null, firstPage);

        // then
        assertThat(result.getContent())
                .extracting(Member::getUsername)
                .containsExactly("rptuserB");
    }

    @Test
    @DisplayName("[API-401] 일치하는 회원이 없으면 빈 페이지를 반환한다")
    void searchForAdmin_noMatch_emptyPage() {
        // when
        Page<Member> result = memberRepository.searchForAdmin("존재하지않는검색어zz", null, null, firstPage);

        // then
        assertThat(result.getContent()).isEmpty();
        assertThat(result.getTotalElements()).isZero();
    }

    @Test
    @DisplayName("[API-401] 조건이 모두 null이면 전체 회원을 조회한다")
    void searchForAdmin_allConditionsNull_returnsAll() {
        // when
        Page<Member> result = memberRepository.searchForAdmin(null, null, null, firstPage);

        // then (기존 개발 데이터가 있을 수 있으니 전체 개수와 비교)
        assertThat(result.getTotalElements()).isEqualTo(memberRepository.count());
    }

    // ===================================================
    // 역할(role) · 상태(status) 조건
    // ===================================================

    @Test
    @DisplayName("[API-401] 역할 조건으로 걸러서 조회한다")
    void searchForAdmin_role_filtered() {
        // when
        Page<Member> result = memberRepository.searchForAdmin("rptuser", MemberRole.WRITER, null, firstPage);

        // then
        assertThat(result.getContent())
                .extracting(Member::getUsername)
                .containsExactly("rptuserB");
    }

    @Test
    @DisplayName("[API-401] 상태 조건으로 걸러서 조회한다")
    void searchForAdmin_status_filtered() {
        // when
        Page<Member> result = memberRepository.searchForAdmin("rptuser", null, MemberStatus.SUSPENDED, firstPage);

        // then
        assertThat(result.getContent())
                .extracting(Member::getUsername)
                .containsExactly("rptuserC");
    }

    @Test
    @DisplayName("[API-401] 검색어·역할·상태 조건을 모두 만족하는 회원만 조회한다 (AND)")
    void searchForAdmin_allConditions_and() {
        // when
        Page<Member> result = memberRepository.searchForAdmin(
                "rptuser", MemberRole.USER, MemberStatus.ACTIVE, firstPage);

        // then
        assertThat(result.getContent())
                .extracting(Member::getUsername)
                .containsExactly("rptuserA");
    }

    // ===================================================
    // 페이징
    // ===================================================

    @Test
    @DisplayName("[API-401] 페이지 크기만큼만 조회하고 전체 개수·다음 페이지 여부를 알려준다")
    void searchForAdmin_paging_pageInfo() {
        // when
        Page<Member> result = memberRepository.searchForAdmin("rptuser", null, null, PageRequest.of(0, 2));

        // then
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(3);
        assertThat(result.getTotalPages()).isEqualTo(2);
        assertThat(result.hasNext()).isTrue();
    }

    // ===================================================
    // [API-404] 작성자 신청 상태별 조회
    // ===================================================

    @Test
    @DisplayName("[API-404] 신청 상태가 PENDING인 회원만 조회한다")
    void findByWriterApplyStatus_pending_onlyPending() {
        // given (setUp 회원: A·C = NONE, B = APPROVED)
        savePendingMember("rptapply1", LocalDateTime.of(2099, 1, 1, 9, 0));
        savePendingMember("rptapply2", LocalDateTime.of(2099, 1, 2, 9, 0));
        em.flush();
        em.clear();

        // when
        Page<Member> result = memberRepository.findByWriterApplyStatus(
                WriterApplyStatus.PENDING, latestApplied());

        // then (DB에 원래 있던 신청자가 섞일 수 있으니 전체 개수는 비교하지 않음)
        assertThat(result.getContent())
                .allMatch(m -> m.getWriterApplyStatus() == WriterApplyStatus.PENDING);
        assertThat(result.getContent())
                .extracting(Member::getUsername)
                .contains("rptapply1", "rptapply2")
                .doesNotContain("rptuserA", "rptuserB", "rptuserC");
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
