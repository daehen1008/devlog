package com.ptech.devlog.member.controller;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.mapping.JpaMetamodelMappingContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import com.ptech.devlog.global.config.SecurityConfig;
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.global.exception.GlobalExceptionHandler;
import com.ptech.devlog.global.security.JwtAccessDeniedHandler;
import com.ptech.devlog.global.security.JwtAuthenticationEntryPoint;
import com.ptech.devlog.global.security.JwtProvider;

import com.ptech.devlog.member.dto.MemberDto;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberRole;
import com.ptech.devlog.member.repository.MemberRepository;
import com.ptech.devlog.member.service.MemberService;

/**
 * [API-014] 회원 탈퇴 Controller 테스트
 *
 * - 정상 회원 탈퇴 요청 검증
 * - 비밀번호 불일치 예외 응답 검증
 * - 요청 DTO 유효성 검증
 * - JWT 인증 및 비로그인 접근 차단
 * - 탈퇴 회원의 기존 JWT 접근 차단
 */
@WebMvcTest(MemberController.class)
@Import({
        SecurityConfig.class,
        JwtProvider.class,
        JwtAuthenticationEntryPoint.class,
        JwtAccessDeniedHandler.class,
        GlobalExceptionHandler.class
})
@TestPropertySource(properties = {
        "jwt.secret=MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=",
        "jwt.expiration=3600000"
})
class WithdrawControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtProvider jwtProvider;

    @MockitoBean
    private MemberService memberService;

    @MockitoBean
    private MemberRepository memberRepository;

    // JPA Auditing 초기화 오류 방지
    @MockitoBean
    private JpaMetamodelMappingContext jpaMappingContext;

    private static final Long MEMBER_ID = 1L;

    private static final String API_URL =
            "/api/members/me";

    private static final String CORRECT_PASSWORD =
            "Test1234!";

    private static final String WRONG_PASSWORD =
            "Wrong1234!";

    /**
     * 테스트용 정상 회원 생성
     */
    private Member createMember() {

        Member member = Member.builder()
                .email("withdrawtest@devlog.com")
                .password("encodedPassword")
                .username("withdrawtest")
                .nickname("탈퇴테스트회원")
                .build();

        // 테스트 회원 ID 설정
        ReflectionTestUtils.setField(
                member, "id", MEMBER_ID);

        return member;
    }

    /**
     * 정상 회원의 JWT 생성
     */
    private String createAccessToken() {

        Member member = createMember();

        // JWT 인증 필터에서 정상 회원 반환
        when(memberRepository.findById(MEMBER_ID))
                .thenReturn(Optional.of(member));

        // 실제 JWT 발급
        return jwtProvider.generateToken(
                MEMBER_ID, MemberRole.USER);
    }

    /**
     * 회원 탈퇴 요청 JSON 생성
     */
    private String createRequestBody(String password) {

        return """
                {
                    "password": "%s"
                }
                """.formatted(password);
    }

    /**
     * [API-014] 정상 회원 탈퇴 요청
     */
    @Test
    @DisplayName("[API-014] 정상 회원 탈퇴 요청 시 200 SUCCESS를 반환한다")
    void withdraw_success_returns200()
            throws Exception {

        // Given
        String accessToken = createAccessToken();

        String requestBody =
                createRequestBody(CORRECT_PASSWORD);

        // When & Then
        mockMvc.perform(
                delete(API_URL)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("SUCCESS"));

        // JWT 인증 과정에서 회원 조회 확인
        verify(memberRepository).findById(MEMBER_ID);

        // 올바른 회원 ID와 요청값이 Service에 전달되는지 확인
        verify(memberService).withdraw(
                MEMBER_ID,
                new MemberDto.WithdrawRequest(
                        CORRECT_PASSWORD));
    }

    /**
     * [API-014] 비밀번호 불일치 예외 응답
     */
    @Test
    @DisplayName("[API-014] 비밀번호가 틀리면 400 INVALID_INPUT을 반환한다")
    void withdraw_wrongPassword_returns400()
            throws Exception {

        // Given
        String accessToken = createAccessToken();

        MemberDto.WithdrawRequest request =
                new MemberDto.WithdrawRequest(
                        WRONG_PASSWORD);

        // Service에서 비밀번호 불일치 예외 발생 설정
        doThrow(new BusinessException(
                ErrorCode.INVALID_INPUT))
                .when(memberService)
                .withdraw(MEMBER_ID, request);

        // When & Then
        mockMvc.perform(
                delete(API_URL)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(
                                createRequestBody(WRONG_PASSWORD))
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code")
                        .value("INVALID_INPUT"));

        verify(memberRepository).findById(MEMBER_ID);

        verify(memberService).withdraw(
                MEMBER_ID, request);
    }

    /**
     * [API-014] 빈 비밀번호 입력 검증
     */
    @Test
    @DisplayName("[API-014] 비밀번호가 비어 있으면 400 INVALID_INPUT을 반환한다")
    void withdraw_emptyPassword_returns400()
            throws Exception {

        // Given
        String accessToken = createAccessToken();

        // When & Then
        mockMvc.perform(
                delete(API_URL)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createRequestBody(""))
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code")
                        .value("INVALID_INPUT"))
                .andExpect(jsonPath("$.data[0].field")
                        .value("password"))
                .andExpect(jsonPath("$.data[0].reason")
                        .value("비밀번호는 필수입니다."));

        verify(memberRepository).findById(MEMBER_ID);

        // 유효성 검사 실패 시 Service 호출 방지
        verifyNoInteractions(memberService);
    }

    /**
     * [API-014] 비밀번호 필드 누락 검증
     */
    @Test
    @DisplayName("[API-014] 비밀번호 필드가 누락되면 400 INVALID_INPUT을 반환한다")
    void withdraw_missingPassword_returns400()
            throws Exception {

        // Given
        String accessToken = createAccessToken();

        // 비밀번호 필드가 없는 JSON
        String requestBody = "{}";

        // When & Then
        mockMvc.perform(
                delete(API_URL)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code")
                        .value("INVALID_INPUT"))
                .andExpect(jsonPath("$.data[0].field")
                        .value("password"))
                .andExpect(jsonPath("$.data[0].reason")
                        .value("비밀번호는 필수입니다."));

        verify(memberRepository).findById(MEMBER_ID);

        verifyNoInteractions(memberService);
    }

    /**
     * [API-014] 비로그인 접근 차단
     */
    @Test
    @DisplayName("[API-014] 로그인하지 않으면 401 UNAUTHORIZED를 반환한다")
    void withdraw_withoutLogin_returns401()
            throws Exception {

        // Given
        String requestBody =
                createRequestBody(CORRECT_PASSWORD);

        // When & Then: JWT 없이 탈퇴 요청
        mockMvc.perform(
                delete(API_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
        )
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code")
                        .value("UNAUTHORIZED"));

        // 인증 실패 시 회원 조회 및 탈퇴 로직 실행 방지
        verifyNoInteractions(memberRepository);
        verifyNoInteractions(memberService);
    }

    /**
     * [API-014] 탈퇴 회원의 기존 JWT 접근 차단
     */
    @Test
    @DisplayName("[API-014] 탈퇴한 회원의 기존 JWT로 접근하면 401 UNAUTHORIZED를 반환한다")
    void withdrawnMember_existingToken_returns401()
            throws Exception {

        // Given: 정상 회원 생성
        Member member = createMember();

        // 회원 탈퇴 전 JWT 발급
        String accessToken =
                jwtProvider.generateToken(
                        MEMBER_ID, MemberRole.USER);

        // 회원 탈퇴 처리
        member.withdraw();

        // JWT 인증 필터에서 탈퇴 회원 반환
        when(memberRepository.findById(MEMBER_ID))
                .thenReturn(Optional.of(member));

        // When & Then: 탈퇴 전 발급받은 JWT로 내 정보 조회
        mockMvc.perform(
                get(API_URL)
                        .header(
                                HttpHeaders.AUTHORIZATION,
                                "Bearer " + accessToken)
        )
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code")
                        .value("UNAUTHORIZED"));

        // JWT 인증 필터에서 현재 회원 상태 조회 확인
        verify(memberRepository).findById(MEMBER_ID);

        // 탈퇴 회원의 Service 접근 방지
        verifyNoInteractions(memberService);
    }
}