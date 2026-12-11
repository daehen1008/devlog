package com.ptech.devlog.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import com.ptech.devlog.admin.dto.AdminDto;
import com.ptech.devlog.global.response.PageResponse;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberRole;
import com.ptech.devlog.member.entity.MemberStatus;
import com.ptech.devlog.member.repository.MemberRepository;

/**
 * MemberService 단위 테스트
 * - Spring 없이 실행 (MockitoExtension)
 * - MemberRepository는 가짜(Mock)로 대체 → DB 없이 서비스 로직만 검증
 */
@ExtendWith(MockitoExtension.class)
class MemberServiceTest {

    @Mock
    MemberRepository memberRepository;   // 가짜 Repository

    @InjectMocks
    MemberService memberService;         // 가짜 Repository가 주입된 진짜 Service

    // ===================================================
    // [API-401] 관리자 회원 목록 조회 - getMembersForAdmin
    // ===================================================

    @Test
    @DisplayName("[API-401] 조회 결과를 MemberItem으로 변환하고, 페이지 번호는 1부터 내려준다")
    void getMembersForAdmin_found_returnsPageResponse() {
        // given
        Page<Member> page = new PageImpl<>(
                List.of(createMember(1L, "user1"), createMember(2L, "user2")),
                PageRequest.of(0, 10),
                2);
        given(memberRepository.searchForAdmin(any(), any(), any(), any(Pageable.class)))
                .willReturn(page);

        // when
        PageResponse<AdminDto.MemberItem> result =
                memberService.getMembersForAdmin(null, null, null, 1, 10);

        // then
        assertThat(result.content())
                .extracting(AdminDto.MemberItem::username)
                .containsExactly("user1", "user2");
        assertThat(result.page()).isEqualTo(1);          // JPA는 0 → 응답은 1
        assertThat(result.totalElements()).isEqualTo(2);
        assertThat(result.hasNext()).isFalse();
    }

    @Test
    @DisplayName("[API-401] 조회 결과가 없으면 null이 아닌 빈 목록을 반환한다")
    void getMembersForAdmin_noResult_returnsEmptyList() {
        // given
        givenEmptyResult();

        // when
        PageResponse<AdminDto.MemberItem> result =
                memberService.getMembersForAdmin("없는회원", null, null, 1, 10);

        // then
        assertThat(result.content()).isNotNull().isEmpty();
        assertThat(result.totalElements()).isZero();
    }

    @Test
    @DisplayName("[API-401] 검색어의 앞뒤 공백을 제거해서 조회한다")
    void getMembersForAdmin_keywordWithSpaces_trimmed() {
        // given
        givenEmptyResult();

        // when
        memberService.getMembersForAdmin("  kim  ", null, null, 1, 10);

        // then
        then(memberRepository).should()
                .searchForAdmin(eq("kim"), isNull(), isNull(), any(Pageable.class));
    }

    @Test
    @DisplayName("[API-401] 검색어가 공백뿐이면 검색 조건 없이(null) 조회한다")
    void getMembersForAdmin_blankKeyword_searchesWithNull() {
        // given
        givenEmptyResult();

        // when
        memberService.getMembersForAdmin("   ", null, null, 1, 10);

        // then
        then(memberRepository).should()
                .searchForAdmin(isNull(), isNull(), isNull(), any(Pageable.class));
    }

    @Test
    @DisplayName("[API-401] 역할·상태 조건을 그대로 Repository에 전달한다")
    void getMembersForAdmin_roleAndStatus_passedToRepository() {
        // given
        givenEmptyResult();

        // when
        memberService.getMembersForAdmin(null, MemberRole.WRITER, MemberStatus.SUSPENDED, 1, 10);

        // then
        then(memberRepository).should()
                .searchForAdmin(isNull(), eq(MemberRole.WRITER), eq(MemberStatus.SUSPENDED), any(Pageable.class));
    }

    @Test
    @DisplayName("[API-401] 화면의 1페이지를 JPA의 0페이지로 바꾸고, 가입일 최신순으로 정렬한다")
    void getMembersForAdmin_page1_convertsToPage0AndSortsByCreatedAtDesc() {
        // given
        givenEmptyResult();

        // when
        memberService.getMembersForAdmin(null, null, null, 1, 10);

        // then
        Pageable pageable = capturePageable();
        assertThat(pageable.getPageNumber()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(10);
        assertThat(pageable.getSort().getOrderFor("createdAt").getDirection())
                .isEqualTo(Sort.Direction.DESC);
    }

    @Test
    @DisplayName("[API-401] 페이지 번호가 0 이하면 첫 페이지로 조회한다")
    void getMembersForAdmin_pageZeroOrNegative_firstPage() {
        // given
        givenEmptyResult();

        // when
        memberService.getMembersForAdmin(null, null, null, -3, 10);

        // then
        assertThat(capturePageable().getPageNumber()).isZero();
    }

    @Test
    @DisplayName("[API-401] 한 페이지 크기가 50을 넘으면 50으로 제한한다")
    void getMembersForAdmin_sizeOver50_limitedTo50() {
        // given
        givenEmptyResult();

        // when
        memberService.getMembersForAdmin(null, null, null, 1, 1000);

        // then
        assertThat(capturePageable().getPageSize()).isEqualTo(50);
    }

    @Test
    @DisplayName("[API-401] 한 페이지 크기가 0 이하면 1로 조회한다")
    void getMembersForAdmin_sizeZeroOrNegative_atLeast1() {
        // given
        givenEmptyResult();

        // when
        memberService.getMembersForAdmin(null, null, null, 1, 0);

        // then
        assertThat(capturePageable().getPageSize()).isEqualTo(1);
    }

    // ===================================================
    // 테스트 도우미 메서드
    // ===================================================

    /** 테스트용 회원 생성 (DB 저장을 안 하니 id는 직접 넣어줌) */
    private Member createMember(Long id, String username) {
        Member member = Member.builder()
                .email(username + "@test.com")
                .password("encoded-password")
                .username(username)
                .nickname(username + "닉네임")
                .build();
        ReflectionTestUtils.setField(member, "id", id);
        return member;
    }

    /** Repository가 빈 결과를 돌려주도록 설정 */
    private void givenEmptyResult() {
        given(memberRepository.searchForAdmin(any(), any(), any(), any(Pageable.class)))
                .willReturn(Page.empty(PageRequest.of(0, 10)));
    }

    /** Service가 Repository에 넘긴 Pageable을 꺼내 옴 */
    private Pageable capturePageable() {
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        then(memberRepository).should()
                .searchForAdmin(any(), any(), any(), captor.capture());
        return captor.getValue();
    }
}
