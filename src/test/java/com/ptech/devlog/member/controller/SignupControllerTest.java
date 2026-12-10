package com.ptech.devlog.member.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import com.ptech.devlog.global.exception.GlobalExceptionHandler;
import com.ptech.devlog.member.dto.AuthDto;
import com.ptech.devlog.member.service.AuthService;

/**
 * 인증 Controller 테스트
 *
 * [API-001] 회원가입 API의 HTTP 응답 상태와
 * @Valid를 통한 입력값 검증을 확인한다.
 *
 * AuthService는 Mock 객체로 대체하므로
 * 실제 데이터베이스에는 접근하지 않는다.
 */
@ExtendWith(MockitoExtension.class)
class SignupControllerTest {

    // HTTP 요청 및 응답을 테스트하기 위한 객체
    private MockMvc mockMvc;

    // 실제 AuthService 대신 사용할 가짜 객체
    @Mock
    private AuthService authService;

    /**
     * 각 테스트 실행 전에 Controller 테스트 환경 구성
     */
    @BeforeEach
    void setUp() {

        // @Valid 입력값 검증 기능 설정
        LocalValidatorFactoryBean validator =
                new LocalValidatorFactoryBean();

        validator.afterPropertiesSet();

        // AuthController와 공통 예외 처리기 등록
        mockMvc = MockMvcBuilders
                .standaloneSetup(new AuthController(authService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    /**
     * 회원가입 요청에 사용할 JSON 생성
     */
    private String createSignupJson(
            String email,
            String password,
            String username,
            String nickname) {

        return """
                {
                    "email": "%s",
                    "password": "%s",
                    "username": "%s",
                    "nickname": "%s"
                }
                """.formatted(
                        email,
                        password,
                        username,
                        nickname
                );
    }

    /**
     * [API-001] 정상 회원가입 응답 검증
     */
    @Test
    @DisplayName("[API-001] 가입에 성공하면 201 CREATED로 응답한다")
    void signupSuccess() throws Exception {

        // ===== Given =====

        String requestJson = createSignupJson(
                "test@devlog.com",
                "Test1234!",
                "testuser",
                "테스트회원"
        );

        // Service가 반환할 가상의 회원가입 결과
        when(authService.signup(any(AuthDto.SignupRequest.class)))
                .thenReturn(
                        new AuthDto.SignupResponse(
                                1L,
                                "testuser"
                        )
                );

        // ===== When & Then =====

        mockMvc.perform(
                post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson)
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data.memberId").value(1))
                .andExpect(jsonPath("$.data.username").value("testuser"));

        // 회원가입 Service가 호출되었는지 확인
        verify(authService).signup(any(AuthDto.SignupRequest.class));
    }

    /**
     * [API-001] 이메일 형식 검증
     */
    @Test
    @DisplayName("[API-001] 이메일 형식이 아니면 400 INVALID_INPUT")
    void invalidEmail() throws Exception {

        // ===== Given =====

        String requestJson = createSignupJson(
                "invalidemail",
                "Test1234!",
                "testuser",
                "테스트회원"
        );

        // ===== When & Then =====

        mockMvc.perform(
                post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson)
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.data[0].field").value("email"));

        // 유효성 검증 실패 시 Service가 호출되지 않아야 한다.
        verifyNoInteractions(authService);
    }

    /**
     * [API-001] 비밀번호 조건 검증
     */
    @Test
    @DisplayName("[API-001] 비밀번호가 8~20자 영문·숫자·특수문자 조합이 아니면 400 INVALID_INPUT")
    void invalidPassword() throws Exception {

        // ===== Given =====

        // 특수문자가 포함되지 않은 비밀번호
        String requestJson = createSignupJson(
                "test@devlog.com",
                "Test1234",
                "testuser",
                "테스트회원"
        );

        // ===== When & Then =====

        mockMvc.perform(
                post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson)
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.data[0].field").value("password"));

        verifyNoInteractions(authService);
    }

    /**
     * [API-001] 아이디 조건 검증
     */
    @Test
    @DisplayName("[API-001] 아이디가 영문 소문자·숫자·_ 4~20자가 아니면 400 INVALID_INPUT")
    void invalidUsername() throws Exception {

        // ===== Given =====

        // 영문 대문자가 포함된 아이디
        String requestJson = createSignupJson(
                "test@devlog.com",
                "Test1234!",
                "TestUser",
                "테스트회원"
        );

        // ===== When & Then =====

        mockMvc.perform(
                post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson)
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.data[0].field").value("username"));

        verifyNoInteractions(authService);
    }

    /**
     * [API-001] 닉네임 길이 검증
     */
    @Test
    @DisplayName("[API-001] 닉네임이 2~20자가 아니면 400 INVALID_INPUT")
    void invalidNickname() throws Exception {

        // ===== Given =====

        // 최소 길이 조건을 충족하지 않는 닉네임
        String requestJson = createSignupJson(
                "test@devlog.com",
                "Test1234!",
                "testuser",
                "가"
        );

        // ===== When & Then =====

        mockMvc.perform(
                post("/api/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson)
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.data[0].field").value("nickname"));

        verifyNoInteractions(authService);
    }
}