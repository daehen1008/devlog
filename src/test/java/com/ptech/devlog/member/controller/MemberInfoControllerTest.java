package com.ptech.devlog.member.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
 * [API-011, API-012] 내 정보 조회 및 수정 Controller 테스트
 *
 * - JWT 인증 및 비로그인 접근 차단 검증
 * - 요청 DTO의 닉네임 유효성 검증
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
class MemberInfoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtProvider jwtProvider;

    @MockitoBean
    private MemberService memberService;

    @MockitoBean
    private MemberRepository memberRepository;
    
    @MockitoBean
    private JpaMetamodelMappingContext jpaMappingContext;

    private static final Long MEMBER_ID = 1L;

    private static final String API_URL =
            "/api/members/me";

    /**
     * 정상 회원 객체 생성 및 JWT 발급
     */
    private String createAccessToken() {

        // 1. 테스트용 정상 회원 생성
        Member member = Member.builder()
                .email("membertest@devlog.com")
                .password("encodedPassword")
                .username("membertest")
                .nickname("테스트회원")
                .build();

        // 2. 테스트 회원 ID 설정
        ReflectionTestUtils.setField(
                member, "id", MEMBER_ID);

        // 3. JWT 인증 필터의 회원 조회 처리
        when(memberRepository.findById(MEMBER_ID))
                .thenReturn(Optional.of(member));

        // 4. 실제 JwtProvider를 이용하여 JWT 생성
        return jwtProvider.generateToken(
                MEMBER_ID, MemberRole.USER);
    }

    /**
     * [API-011] 비로그인 상태 내 정보 조회
     */
    @Test
    @DisplayName("[API-011·012] 로그인하지 않으면 401 UNAUTHORIZED (내 정보 조회)")
    void getMyInfo_withoutLogin_returns401()
            throws Exception {

        // When & Then
        mockMvc.perform(
                get(API_URL)
        )
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        // 인증 실패 시 Service가 호출되지 않아야 함
        verifyNoInteractions(memberService);
    }

    /**
     * [API-012] 비로그인 상태 내 정보 수정
     */
    @Test
    @DisplayName("[API-011·012] 로그인하지 않으면 401 UNAUTHORIZED (내 정보 수정)")
    void updateMyInfo_withoutLogin_returns401()
            throws Exception {

        // Given
        String requestBody = """
                {
                    "nickname": "수정닉네임",
                    "bio": "수정된 소개글",
                    "profileImageUrl": "https://example.com/profile.png"
                }
                """;

        // When & Then
        mockMvc.perform(
                patch(API_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
        )
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        // 인증 실패 시 Service가 호출되지 않아야 함
        verifyNoInteractions(memberService);
    }

    /**
     * [API-012] 닉네임 최소 길이 검증
     */
    @Test
    @DisplayName("[API-012] 닉네임이 2~20자가 아니면 400 INVALID_INPUT (1자)")
    void updateMyInfo_nicknameTooShort_returns400()
            throws Exception {

        // Given
        String accessToken = createAccessToken();

        String requestBody = """
                {
                    "nickname": "가",
                    "bio": "테스트 소개글",
                    "profileImageUrl": "https://example.com/profile.png"
                }
                """;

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
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.data[0].field").value("nickname"))
                .andExpect(jsonPath("$.data[0].reason")
                        .value("닉네임은 2~20자입니다."));

        // JWT 인증 과정에서 회원 조회 확인
        verify(memberRepository).findById(MEMBER_ID);

        // 유효성 검사 실패 시 Service 호출 방지
        verifyNoInteractions(memberService);
    }

    /**
     * [API-012] 닉네임 최대 길이 검증
     */
    @Test
    @DisplayName("[API-012] 닉네임이 2~20자가 아니면 400 INVALID_INPUT (21자)")
    void updateMyInfo_nicknameTooLong_returns400()
            throws Exception {

        // Given
        String accessToken = createAccessToken();

        // 21자 닉네임 생성
        String longNickname = "가".repeat(21);

        String requestBody = """
                {
                    "nickname": "%s",
                    "bio": "테스트 소개글",
                    "profileImageUrl": "https://example.com/profile.png"
                }
                """.formatted(longNickname);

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
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.data[0].field").value("nickname"))
                .andExpect(jsonPath("$.data[0].reason")
                        .value("닉네임은 2~20자입니다."));

        // JWT 인증 과정에서 회원 조회 확인
        verify(memberRepository).findById(MEMBER_ID);

        // 유효성 검사 실패 시 Service 호출 방지
        verifyNoInteractions(memberService);
    }
}