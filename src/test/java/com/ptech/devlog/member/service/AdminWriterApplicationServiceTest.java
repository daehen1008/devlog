package com.ptech.devlog.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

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
import com.ptech.devlog.member.entity.WriterApplyStatus;
import com.ptech.devlog.member.repository.MemberRepository;

/**
 * MemberService 단위 테스트 - 관리자 작성자 신청 처리 (API-404, 405)
 * - Spring 없이 실행 (MockitoExtension)
 * - MemberRepository는 가짜(Mock)로 대체 → DB 없이 서비스 로직만 검증
 * - 사용자가 신청하는 쪽(API-015)은 WriterApplicationServiceTest 참고
 */
@ExtendWith(MockitoExtension.class)
class AdminWriterApplicationServiceTest {

    @Mock
    MemberRepository memberRepository;   // 가짜 Repository

    @InjectMocks
    MemberService memberService;         // 가짜 Repository가 주입된 진짜 Service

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
}
