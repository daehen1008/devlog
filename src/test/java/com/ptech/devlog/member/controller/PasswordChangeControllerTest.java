package com.ptech.devlog.member.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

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
import com.ptech.devlog.global.exception.GlobalExceptionHandler;
import com.ptech.devlog.global.security.JwtAccessDeniedHandler;
import com.ptech.devlog.global.security.JwtAuthenticationEntryPoint;
import com.ptech.devlog.global.security.JwtProvider;

import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberRole;
import com.ptech.devlog.member.repository.MemberRepository;
import com.ptech.devlog.member.service.MemberService;

/**
 * [API-013] 비밀번호 변경 Controller 테스트
 *
 * - 새 비밀번호 길이 및 문자 조합 검증
 * - JWT 인증 및 비로그인 접근 차단 검증
 * - 실제 Spring Security 필터 적용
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
class PasswordChangeControllerTest {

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
            "/api/members/me/password";

    private static final String CURRENT_PASSWORD =
            "Test1234!";

    /**
     * 정상 회원 생성 및 JWT 발급
     */
    private String createAccessToken() {

        // 1. 테스트용 정상 회원 생성
        Member member = Member.builder()
                .email("passwordtest@devlog.com")
                .password("encodedPassword")
                .username("passwordtest")
                .nickname("테스트회원")
                .build();

        // 2. 테스트 회원 ID 설정
        ReflectionTestUtils.setField(
                member, "id", MEMBER_ID);

        // 3. JWT 인증 필터의 회원 조회 설정
        when(memberRepository.findById(MEMBER_ID))
                .thenReturn(Optional.of(member));

        // 4. 실제 JWT 발급
        return jwtProvider.generateToken(
                MEMBER_ID, MemberRole.USER);
    }

    /**
     * 비밀번호 변경 요청 JSON 생성
     */
    private String createRequestBody(String newPassword) {

        return """
                {
                    "currentPassword": "%s",
                    "newPassword": "%s"
                }
                """.formatted(
                        CURRENT_PASSWORD,
                        newPassword);
    }

    /**
     * 잘못된 새 비밀번호의 공통 검증
     */
    private void assertInvalidNewPassword(String newPassword)
            throws Exception {

        // Given
        String accessToken = createAccessToken();

        String requestBody =
                createRequestBody(newPassword);

        // When & Then
        mockMvc.perform(
                patch(API_URL)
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
                        .value("newPassword"))
                .andExpect(jsonPath("$.data[0].reason")
                        .value("비밀번호는 8~20자, 영문·숫자·특수문자를 포함해야 합니다."));

        // JWT 인증 과정에서 회원 조회 확인
        verify(memberRepository).findById(MEMBER_ID);

        // 유효성 검사 실패 시 Service 호출 방지
        verifyNoInteractions(memberService);
    }

    /**
     * [API-013] 새 비밀번호 최소 길이 검증
     */
    @Test
    @DisplayName("[API-013] 새 비밀번호가 8자 미만이면 400 INVALID_INPUT")
    void changePassword_passwordTooShort_returns400()
            throws Exception {

        // 영문, 숫자, 특수문자를 포함한 7자
        assertInvalidNewPassword("Test12!");
    }

    /**
     * [API-013] 새 비밀번호 최대 길이 검증
     */
    @Test
    @DisplayName("[API-013] 새 비밀번호가 20자를 초과하면 400 INVALID_INPUT")
    void changePassword_passwordTooLong_returns400()
            throws Exception {

        // 영문 19자 + 숫자 1자 + 특수문자 1자
        String longPassword =
                "a".repeat(19) + "1!";

        assertInvalidNewPassword(longPassword);
    }

    /**
     * [API-013] 새 비밀번호 영문 포함 여부 검증
     */
    @Test
    @DisplayName("[API-013] 새 비밀번호에 영문이 없으면 400 INVALID_INPUT")
    void changePassword_withoutLetter_returns400()
            throws Exception {

        assertInvalidNewPassword("12345678!");
    }

    /**
     * [API-013] 새 비밀번호 숫자 포함 여부 검증
     */
    @Test
    @DisplayName("[API-013] 새 비밀번호에 숫자가 없으면 400 INVALID_INPUT")
    void changePassword_withoutNumber_returns400()
            throws Exception {

        assertInvalidNewPassword("Password!");
    }

    /**
     * [API-013] 새 비밀번호 특수문자 포함 여부 검증
     */
    @Test
    @DisplayName("[API-013] 새 비밀번호에 특수문자가 없으면 400 INVALID_INPUT")
    void changePassword_withoutSpecialCharacter_returns400()
            throws Exception {

        assertInvalidNewPassword("Password1234");
    }

    /**
     * [API-013] 비로그인 접근 차단 검증
     */
    @Test
    @DisplayName("[API-013] 로그인하지 않으면 401 UNAUTHORIZED")
    void changePassword_withoutLogin_returns401()
            throws Exception {

        // Given: 정상적인 비밀번호 변경 요청
        String requestBody =
                createRequestBody("Change1234!");

        // When & Then: JWT 없이 요청
        mockMvc.perform(
                patch(API_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
        )
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code")
                        .value("UNAUTHORIZED"));

        // 인증 실패 시 Service 호출 방지
        verifyNoInteractions(memberService);
    }
}