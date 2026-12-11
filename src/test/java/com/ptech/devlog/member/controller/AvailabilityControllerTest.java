package com.ptech.devlog.member.controller;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.global.exception.GlobalExceptionHandler;
import com.ptech.devlog.member.dto.AuthDto;
import com.ptech.devlog.member.service.AuthService;

/**
 * [API-003] 이메일·아이디 중복 확인 Controller 테스트
 *
 * MockMvc를 이용하여 HTTP 상태 코드와
 * JSON 응답 형식 및 예외 처리를 검증한다.
 *
 * 실제 데이터베이스에는 접근하지 않는다.
 */
@ExtendWith(MockitoExtension.class)
class AvailabilityControllerTest {

    // 실제 Service 대신 사용할 Mock 객체
    @Mock
    private AuthService authService;

    // 가상의 HTTP 요청 및 응답 테스트 객체
    private MockMvc mockMvc;

    // 공통 테스트 데이터
    private static final String URL =
            "/api/auth/availability";

    private static final String EMAIL =
            "test@devlog.com";

    private static final String USERNAME =
            "testuser";


    // ==========================================
    // 테스트 실행 전 환경 설정
    // ==========================================

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
                .standaloneSetup(
                        new AuthController(authService))
                .setControllerAdvice(
                        new GlobalExceptionHandler())
                .build();
    }


    // ==========================================
    // 1. 사용 가능한 이메일 확인
    // ==========================================

    @Test
    @DisplayName("[API-003] 사용 가능한 이메일이면 200과 available true를 반환한다")
    void availability_사용가능한이메일() throws Exception {

        // given
        given(authService.checkAvailability(EMAIL, null))
                .willReturn(
                        new AuthDto.AvailabilityResponse(true));

        // when & then
        mockMvc.perform(get(URL)
                        .param("email", EMAIL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data.available").value(true));

        // Service 호출 검증
        then(authService).should()
                .checkAvailability(EMAIL, null);
    }


    // ==========================================
    // 2. 이미 사용 중인 이메일 확인
    // ==========================================

    @Test
    @DisplayName("[API-003] 이미 사용 중인 이메일이면 200과 available false를 반환한다")
    void availability_중복이메일() throws Exception {

        // given
        given(authService.checkAvailability(EMAIL, null))
                .willReturn(
                        new AuthDto.AvailabilityResponse(false));

        // when & then
        mockMvc.perform(get(URL)
                        .param("email", EMAIL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data.available").value(false));

        then(authService).should()
                .checkAvailability(EMAIL, null);
    }


    // ==========================================
    // 3. 사용 가능한 아이디 확인
    // ==========================================

    @Test
    @DisplayName("[API-003] 사용 가능한 아이디이면 200과 available true를 반환한다")
    void availability_사용가능한아이디() throws Exception {

        // given
        given(authService.checkAvailability(null, USERNAME))
                .willReturn(
                        new AuthDto.AvailabilityResponse(true));

        // when & then
        mockMvc.perform(get(URL)
                        .param("username", USERNAME))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data.available").value(true));

        then(authService).should()
                .checkAvailability(null, USERNAME);
    }


    // ==========================================
    // 4. 이미 사용 중인 아이디 확인
    // ==========================================

    @Test
    @DisplayName("[API-003] 이미 사용 중인 아이디이면 200과 available false를 반환한다")
    void availability_중복아이디() throws Exception {

        // given
        given(authService.checkAvailability(null, USERNAME))
                .willReturn(
                        new AuthDto.AvailabilityResponse(false));

        // when & then
        mockMvc.perform(get(URL)
                        .param("username", USERNAME))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data.available").value(false));

        then(authService).should()
                .checkAvailability(null, USERNAME);
    }


    // ==========================================
    // 5. 이메일과 아이디가 모두 없는 경우
    // ==========================================

    @Test
    @DisplayName("[API-003] 이메일과 아이디가 모두 없으면 400 INVALID_INPUT을 반환한다")
    void availability_입력값없음() throws Exception {

        // given
        given(authService.checkAvailability(null, null))
                .willThrow(
                        new BusinessException(ErrorCode.INVALID_INPUT));

        // when & then
        mockMvc.perform(get(URL))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        then(authService).should()
                .checkAvailability(null, null);
    }


    // ==========================================
    // 6. 이메일과 아이디를 동시에 전달한 경우
    // ==========================================

    @Test
    @DisplayName("[API-003] 이메일과 아이디가 모두 있으면 400 INVALID_INPUT을 반환한다")
    void availability_두입력값존재() throws Exception {

        // given
        given(authService.checkAvailability(EMAIL, USERNAME))
                .willThrow(
                        new BusinessException(ErrorCode.INVALID_INPUT));

        // when & then
        mockMvc.perform(get(URL)
                        .param("email", EMAIL)
                        .param("username", USERNAME))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        then(authService).should()
                .checkAvailability(EMAIL, USERNAME);
    }


    // ==========================================
    // 7. 빈 문자열을 전달한 경우
    // ==========================================

    @Test
    @DisplayName("[API-003] 빈 문자열을 전달하면 400 INVALID_INPUT을 반환한다")
    void availability_빈문자열() throws Exception {

        // given
        given(authService.checkAvailability("", null))
                .willThrow(
                        new BusinessException(ErrorCode.INVALID_INPUT));

        // when & then
        mockMvc.perform(get(URL)
                        .param("email", ""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        then(authService).should()
                .checkAvailability("", null);
    }


    // ==========================================
    // 8. 공백 문자열을 전달한 경우
    // ==========================================

    @Test
    @DisplayName("[API-003] 공백만 전달하면 400 INVALID_INPUT을 반환한다")
    void availability_공백문자열() throws Exception {

        // given
        given(authService.checkAvailability("   ", null))
                .willThrow(
                        new BusinessException(ErrorCode.INVALID_INPUT));

        // when & then
        mockMvc.perform(get(URL)
                        .param("email", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        then(authService).should()
                .checkAvailability("   ", null);
    }

}