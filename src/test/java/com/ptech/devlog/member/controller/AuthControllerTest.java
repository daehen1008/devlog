package com.ptech.devlog.member.controller;

import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import com.ptech.devlog.global.exception.GlobalExceptionHandler;
import com.ptech.devlog.member.service.AuthService;

/**
 * [API-002] 로그인 컨트롤러 테스트
 *
 * MockMvc를 이용하여 로그인 요청의 입력값 검증과
 * HTTP 상태 코드 및 공통 오류 응답을 검증한다.
 */
@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    // 실제 서버 실행 없이 HTTP 요청과 응답을 테스트
    private MockMvc mockMvc;

    // 로그인 서비스의 가짜 객체
    @Mock
    private AuthService authService;

    // 실제 테스트 대상 컨트롤러
    @InjectMocks
    private AuthController authController;

    /**
     * 각 테스트 실행 전에 MockMvc 환경을 구성한다.
     */
    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
                .standaloneSetup(authController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    @DisplayName("[API-002] 이메일이 비어 있으면 400 INVALID_INPUT을 반환한다")
    void login_이메일미입력_입력값검증실패() throws Exception {

        // given
        String requestBody = """
                {
                    "email": "",
                    "password": "Test1234!"
                }
                """;

        // when
        ResultActions result = mockMvc.perform(
                post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
        );

        // then
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        // 입력값 검증 실패 시 서비스가 호출되지 않아야 한다.
        then(authService).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("[API-002] 비밀번호가 비어 있으면 400 INVALID_INPUT을 반환한다")
    void login_비밀번호미입력_입력값검증실패() throws Exception {

        // given
        String requestBody = """
                {
                    "email": "test@devlog.com",
                    "password": ""
                }
                """;

        // when
        ResultActions result = mockMvc.perform(
                post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
        );

        // then
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        // 입력값 검증 실패 시 서비스가 호출되지 않아야 한다.
        then(authService).shouldHaveNoInteractions();
    }
}