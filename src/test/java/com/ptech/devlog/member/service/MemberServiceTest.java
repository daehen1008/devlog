package com.ptech.devlog.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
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
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.global.response.PageResponse;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberRole;
import com.ptech.devlog.member.entity.MemberStatus;
import com.ptech.devlog.member.entity.WriterApplyStatus;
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

    @Test
    @DisplayName("[API-401] 한 페이지 크기가 정확히 50이면 50으로 조회한다 (경계값)")
    void getMembersForAdmin_size50_keeps50() {
        // given
        givenEmptyResult();

        // when
        memberService.getMembersForAdmin(null, null, null, 1, 50);

        // then
        assertThat(capturePageable().getPageSize()).isEqualTo(50);
    }

    @Test
    @DisplayName("[API-401] 한 페이지 크기가 51이면 50으로 제한한다 (경계값)")
    void getMembersForAdmin_size51_limitedTo50() {
        // given
        givenEmptyResult();

        // when
        memberService.getMembersForAdmin(null, null, null, 1, 51);

        // then
        assertThat(capturePageable().getPageSize()).isEqualTo(50);
    }

    @Test
    @DisplayName("[API-401] 응답 필드 8개가 회원 정보와 같다")
    void getMembersForAdmin_found_mapsAllFields() {
        // given
        LocalDateTime createdAt = LocalDateTime.of(2026, 12, 1, 9, 0);
        LocalDateTime lastLoginAt = LocalDateTime.of(2026, 12, 18, 10, 30);

        Member member = createMember(1L, "user1");
        ReflectionTestUtils.setField(member, "createdAt", createdAt);
        ReflectionTestUtils.setField(member, "lastLoginAt", lastLoginAt);

        given(memberRepository.searchForAdmin(any(), any(), any(), any(Pageable.class)))
                .willReturn(new PageImpl<>(List.of(member), PageRequest.of(0, 10), 1));

        // when
        AdminDto.MemberItem item =
                memberService.getMembersForAdmin(null, null, null, 1, 10).content().get(0);

        // then
        assertThat(item.memberId()).isEqualTo(1L);
        assertThat(item.email()).isEqualTo("user1@test.com");
        assertThat(item.username()).isEqualTo("user1");
        assertThat(item.nickname()).isEqualTo("user1닉네임");
        assertThat(item.role()).isEqualTo(MemberRole.USER);
        assertThat(item.status()).isEqualTo(MemberStatus.ACTIVE);
        assertThat(item.createdAt()).isEqualTo(createdAt);
        assertThat(item.lastLoginAt()).isEqualTo(lastLoginAt);
    }

    // ===================================================
    // [API-403] 관리자 회원 정지·해제 - changeStatus
    // ===================================================

    @Test
    @DisplayName("[API-403] SUSPENDED로 요청하면 회원이 정지된다")
    void changeStatus_suspended_memberSuspended() {
        // given
        Member member = createMember(1L, "user1");
        given(memberRepository.findById(1L)).willReturn(Optional.of(member));

        // when
        memberService.changeStatus(1L, MemberStatus.SUSPENDED);

        // then (save()를 부르지 않고 변경 감지로 저장되므로, 회원 객체의 상태를 확인)
        assertThat(member.getStatus()).isEqualTo(MemberStatus.SUSPENDED);
    }

    @Test
    @DisplayName("[API-403] ACTIVE로 요청하면 정지가 해제된다")
    void changeStatus_active_memberActivated() {
        // given
        Member member = createMember(1L, "user1");
        member.suspend();
        given(memberRepository.findById(1L)).willReturn(Optional.of(member));

        // when
        memberService.changeStatus(1L, MemberStatus.ACTIVE);

        // then
        assertThat(member.getStatus()).isEqualTo(MemberStatus.ACTIVE);
    }

    @Test
    @DisplayName("[API-403] WITHDRAWN으로 요청하면 400 INVALID_INPUT 예외가 발생하고 상태는 그대로다")
    void changeStatus_withdrawn_throwsInvalidInput() {
        // given
        Member member = createMember(1L, "user1");
        given(memberRepository.findById(1L)).willReturn(Optional.of(member));

        // when & then
        assertBusinessException(
                () -> memberService.changeStatus(1L, MemberStatus.WITHDRAWN),
                ErrorCode.INVALID_INPUT);
        assertThat(member.getStatus()).isEqualTo(MemberStatus.ACTIVE);
    }

    @Test
    @DisplayName("[API-403] 이미 탈퇴한 회원이면 400 INVALID_INPUT 예외가 발생하고 상태는 그대로다")
    void changeStatus_withdrawnMember_throwsInvalidInput() {
        // given
        Member member = createMember(1L, "user1");
        member.withdraw();
        given(memberRepository.findById(1L)).willReturn(Optional.of(member));

        // when & then
        assertBusinessException(
                () -> memberService.changeStatus(1L, MemberStatus.ACTIVE),
                ErrorCode.INVALID_INPUT);
        assertThat(member.getStatus()).isEqualTo(MemberStatus.WITHDRAWN);
    }

    @Test
    @DisplayName("[API-403] 없는 회원이면 404 MEMBER_NOT_FOUND 예외가 발생한다")
    void changeStatus_memberNotFound_throwsNotFound() {
        // given
        given(memberRepository.findById(999L)).willReturn(Optional.empty());

        // when & then
        assertBusinessException(
                () -> memberService.changeStatus(999L, MemberStatus.SUSPENDED),
                ErrorCode.MEMBER_NOT_FOUND);
    }

    // ===================================================
    // [API-404] 작성자 신청 목록 - getWriterApplications
    // ===================================================

    @Test
    @DisplayName("[API-404] 조회 결과를 WriterApplicationItem으로 변환해서 반환한다")
    void getWriterApplications_found_returnsItems() {
        // given
        Member member = createPendingMember(1L, "user1");
        given(memberRepository.findByWriterApplyStatus(eq(WriterApplyStatus.PENDING), any(Pageable.class)))
                .willReturn(new PageImpl<>(List.of(member), PageRequest.of(0, 10), 1));

        // when
        PageResponse<AdminDto.WriterApplicationItem> result =
                memberService.getWriterApplications(WriterApplyStatus.PENDING, 1, 10);

        // then
        assertThat(result.page()).isEqualTo(1);
        assertThat(result.totalElements()).isEqualTo(1);

        AdminDto.WriterApplicationItem item = result.content().get(0);
        assertThat(item.memberId()).isEqualTo(1L);
        assertThat(item.username()).isEqualTo("user1");
        assertThat(item.nickname()).isEqualTo("user1닉네임");
        assertThat(item.writerApplyReason()).isEqualTo("작가 신청");
        assertThat(item.writerAppliedAt()).isEqualTo(member.getWriterAppliedAt());
    }

    @Test
    @DisplayName("[API-404] 상태가 NONE이면 400 INVALID_INPUT 예외가 발생하고 조회하지 않는다")
    void getWriterApplications_none_throwsInvalidInput() {
        // when & then
        assertBusinessException(
                () -> memberService.getWriterApplications(WriterApplyStatus.NONE, 1, 10),
                ErrorCode.INVALID_INPUT);
        then(memberRepository).should(never())
                .findByWriterApplyStatus(any(), any(Pageable.class));
    }

    @Test
    @DisplayName("[API-404] 신청일 최신순, 같으면 id 내림차순으로 정렬한다")
    void getWriterApplications_sortsByAppliedAtDescThenIdDesc() {
        // given
        given(memberRepository.findByWriterApplyStatus(any(), any(Pageable.class)))
                .willReturn(Page.empty(PageRequest.of(0, 10)));

        // when
        memberService.getWriterApplications(WriterApplyStatus.PENDING, 1, 10);

        // then
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        then(memberRepository).should()
                .findByWriterApplyStatus(eq(WriterApplyStatus.PENDING), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isZero();
        assertThat(captor.getValue().getSort())
                .isEqualTo(Sort.by(Sort.Direction.DESC, "writerAppliedAt", "id"));
    }

    // ===================================================
    // [API-405] 작성자 신청 승인·반려 - processWriterApplication
    // ===================================================

    @Test
    @DisplayName("[API-405] 승인하면 역할이 WRITER, 신청 상태가 APPROVED가 된다")
    void processWriterApplication_approved_becomesWriter() {
        // given
        Member member = createPendingMember(1L, "user1");
        given(memberRepository.findById(1L)).willReturn(Optional.of(member));

        // when
        AdminDto.WriterApplicationProcessResponse response =
                memberService.processWriterApplication(1L, processRequest(WriterApplyStatus.APPROVED));

        // then
        assertThat(member.getRole()).isEqualTo(MemberRole.WRITER);
        assertThat(member.getWriterApplyStatus()).isEqualTo(WriterApplyStatus.APPROVED);

        assertThat(response.memberId()).isEqualTo(1L);
        assertThat(response.role()).isEqualTo(MemberRole.WRITER);
        assertThat(response.writerApplyStatus()).isEqualTo(WriterApplyStatus.APPROVED);
    }

    @Test
    @DisplayName("[API-405] 반려하면 신청 상태가 REJECTED가 되고 역할은 USER 그대로다")
    void processWriterApplication_rejected_keepsUserRole() {
        // given
        Member member = createPendingMember(1L, "user1");
        given(memberRepository.findById(1L)).willReturn(Optional.of(member));

        // when
        AdminDto.WriterApplicationProcessResponse response =
                memberService.processWriterApplication(1L, processRequest(WriterApplyStatus.REJECTED));

        // then
        assertThat(member.getRole()).isEqualTo(MemberRole.USER);
        assertThat(member.getWriterApplyStatus()).isEqualTo(WriterApplyStatus.REJECTED);

        assertThat(response.role()).isEqualTo(MemberRole.USER);
        assertThat(response.writerApplyStatus()).isEqualTo(WriterApplyStatus.REJECTED);
    }

    @Test
    @DisplayName("[API-405] 대기 중인 신청이 없으면 409 WRITER_APPLY_NOT_PENDING 예외가 발생한다")
    void processWriterApplication_notPending_throwsConflict() {
        // given (신청한 적 없는 회원 = NONE)
        Member member = createMember(1L, "user1");
        given(memberRepository.findById(1L)).willReturn(Optional.of(member));

        // when & then
        assertBusinessException(
                () -> memberService.processWriterApplication(1L, processRequest(WriterApplyStatus.APPROVED)),
                ErrorCode.WRITER_APPLY_NOT_PENDING);
        assertThat(member.getRole()).isEqualTo(MemberRole.USER);
    }

    @ParameterizedTest(name = "처리 상태 {0}")
    @EnumSource(value = WriterApplyStatus.class, names = { "PENDING", "NONE" })
    @DisplayName("[API-405] 처리 상태가 승인·반려가 아니면 400 INVALID_INPUT 예외가 발생한다")
    void processWriterApplication_invalidStatus_throwsInvalidInput(WriterApplyStatus status) {
        // given
        Member member = createPendingMember(1L, "user1");
        given(memberRepository.findById(1L)).willReturn(Optional.of(member));

        // when & then
        assertBusinessException(
                () -> memberService.processWriterApplication(1L, processRequest(status)),
                ErrorCode.INVALID_INPUT);
        assertThat(member.getWriterApplyStatus()).isEqualTo(WriterApplyStatus.PENDING);
    }

    @Test
    @DisplayName("[API-405] 없는 회원이면 404 MEMBER_NOT_FOUND 예외가 발생한다")
    void processWriterApplication_memberNotFound_throwsNotFound() {
        // given
        given(memberRepository.findById(999L)).willReturn(Optional.empty());

        // when & then
        assertBusinessException(
                () -> memberService.processWriterApplication(999L, processRequest(WriterApplyStatus.APPROVED)),
                ErrorCode.MEMBER_NOT_FOUND);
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

    /** 작성자 신청 후 승인 대기(PENDING) 중인 회원 생성 */
    private Member createPendingMember(Long id, String username) {
        Member member = createMember(id, username);
        member.applyWriter("작가 신청");
        return member;
    }

    /** 작성자 신청 처리 요청 생성 */
    private AdminDto.WriterApplicationProcessRequest processRequest(WriterApplyStatus status) {
        return new AdminDto.WriterApplicationProcessRequest(status);
    }

    /** 예외 종류(BusinessException)와 ErrorCode까지 확인 */
    private void assertBusinessException(ThrowingCallable action, ErrorCode expected) {
        assertThatThrownBy(action)
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(expected);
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
