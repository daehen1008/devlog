package com.ptech.devlog.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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

import com.ptech.devlog.member.dto.MemberDto;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberRole;
import com.ptech.devlog.member.entity.WriterApplyStatus;
import com.ptech.devlog.member.repository.MemberRepository;

/**
 * [API-011, API-012] 내 정보 조회 및 수정 Service 단위 테스트
 */
@ExtendWith(MockitoExtension.class)
class MemberInfoServiceTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private MemberService memberService;

    private Member member;

    private static final Long MEMBER_ID = 1L;

    /**
     * 각 테스트 실행 전 공통 테스트 회원 생성
     */
    @BeforeEach
    void setUp() {

        member = Member.builder()
                .email("membertest@devlog.com")
                .password("encodedPassword")
                .username("membertest")
                .nickname("기존닉네임")
                .bio("기존 소개글")
                .profileImageUrl("https://example.com/old.png")
                .build();

        // DB에 저장된 회원의 ID를 가정하여 설정
        ReflectionTestUtils.setField(
                member, "id", MEMBER_ID);

        // 회원 조회 시 테스트 회원 반환
        when(memberRepository.findById(MEMBER_ID))
                .thenReturn(Optional.of(member));
    }

    /**
     * [API-011] 내 정보 조회
     */
    @Test
    @DisplayName("[API-011] 로그인한 회원의 정보(memberId, email, username, nickname, bio, profileImageUrl, role, writerApplyStatus)를 반환한다")
    void getMyInfo_success() {

        // Given
        // setUp()에서 테스트 회원 생성 및 Repository 설정

        // When
        MemberDto.MyInfoResponse response =
                memberService.getMyInfo(MEMBER_ID);

        // Then
        assertThat(response.memberId())
                .isEqualTo(MEMBER_ID);

        assertThat(response.email())
                .isEqualTo("membertest@devlog.com");

        assertThat(response.username())
                .isEqualTo("membertest");

        assertThat(response.nickname())
                .isEqualTo("기존닉네임");

        assertThat(response.bio())
                .isEqualTo("기존 소개글");

        assertThat(response.profileImageUrl())
                .isEqualTo("https://example.com/old.png");

        assertThat(response.role())
                .isEqualTo(MemberRole.USER);

        assertThat(response.writerApplyStatus())
                .isEqualTo(WriterApplyStatus.NONE);

        verify(memberRepository).findById(MEMBER_ID);
    }

    /**
     * [API-012] 내 정보 수정
     */
    @Test
    @DisplayName("[API-012] 닉네임·소개·프로필 이미지를 수정하면 바뀐 내 정보를 반환한다")
    void updateMyInfo_success() {

        // Given
        MemberDto.UpdateRequest request =
                new MemberDto.UpdateRequest(
                        "수정닉네임",
                        "수정된 소개글",
                        "https://example.com/new.png"
                );

        // When
        MemberDto.MyInfoResponse response =
                memberService.updateMyInfo(
                        MEMBER_ID, request);

        // Then: 응답 DTO 확인
        assertThat(response.nickname())
                .isEqualTo("수정닉네임");

        assertThat(response.bio())
                .isEqualTo("수정된 소개글");

        assertThat(response.profileImageUrl())
                .isEqualTo("https://example.com/new.png");

        // Then: 실제 엔티티 변경 확인
        assertThat(member.getNickname())
                .isEqualTo("수정닉네임");

        assertThat(member.getBio())
                .isEqualTo("수정된 소개글");

        assertThat(member.getProfileImageUrl())
                .isEqualTo("https://example.com/new.png");

        verify(memberRepository).findById(MEMBER_ID);
    }

    /**
     * [API-012] 이메일 및 아이디 변경 방지
     */
    @Test
    @DisplayName("[API-012] 내 정보를 수정해도 이메일·아이디는 바뀌지 않는다")
    void updateMyInfo_preservesEmailAndUsername() {

        // Given
        String originalEmail = member.getEmail();
        String originalUsername = member.getUsername();

        MemberDto.UpdateRequest request =
                new MemberDto.UpdateRequest(
                        "변경닉네임",
                        "변경된 소개글",
                        "https://example.com/profile.png"
                );

        // When
        MemberDto.MyInfoResponse response =
                memberService.updateMyInfo(
                        MEMBER_ID, request);

        // Then: 엔티티의 기존 정보 유지 확인
        assertThat(member.getEmail())
                .isEqualTo(originalEmail);

        assertThat(member.getUsername())
                .isEqualTo(originalUsername);

        // Then: 응답 DTO의 기존 정보 유지 확인
        assertThat(response.email())
                .isEqualTo(originalEmail);

        assertThat(response.username())
                .isEqualTo(originalUsername);

        // 프로필 수정은 정상적으로 이루어졌는지 확인
        assertThat(response.nickname())
                .isEqualTo("변경닉네임");

        verify(memberRepository).findById(MEMBER_ID);
    }

    /**
     * [API-012] 닉네임 HTML 태그 제거 (NFR-005)
     */
    @Test
    @DisplayName("[API-012] 닉네임의 HTML 태그는 제거되어 저장된다 (NFR-005)")
    void updateMyInfo_removesHtmlTags() {

        // Given
        MemberDto.UpdateRequest request =
                new MemberDto.UpdateRequest(
                        "<b>개발자</b>",
                        "개발자 소개글",
                        "https://example.com/profile.png"
                );

        // When
        MemberDto.MyInfoResponse response =
                memberService.updateMyInfo(
                        MEMBER_ID, request);

        // Then: 응답 DTO에서 HTML 태그 제거 확인
        assertThat(response.nickname())
                .isEqualTo("개발자");

        // Then: 엔티티에서 HTML 태그 제거 확인
        assertThat(member.getNickname())
                .isEqualTo("개발자");

        assertThat(member.getNickname())
                .doesNotContain("<", ">");

        verify(memberRepository).findById(MEMBER_ID);
    }
}