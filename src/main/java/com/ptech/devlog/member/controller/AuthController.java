package com.ptech.devlog.member.controller;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ptech.devlog.global.response.ApiResponse;
import com.ptech.devlog.member.dto.AuthDto;
import com.ptech.devlog.member.service.AuthService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

/**
 * 인증 API: 회원가입·로그인 (API-001 ~ 003)
 * 응답은 모두 ApiResponse(success, code, message, data) 형식
 *
 * 구현 방법: 각 메서드의 TODO 줄처럼 서비스 메서드를 만들고 호출 결과를 ApiResponse.ok(...)에 담는다.
 */
@Tag(name = "인증", description = "회원가입·로그인 (API-001 ~ 003)")
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @Operation(summary = "[API-001] 회원가입", description = "권한: 전체 · 오류: 400 INVALID_INPUT, 409 DUPLICATE_EMAIL / DUPLICATE_USERNAME")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/signup")
    public ApiResponse<AuthDto.SignupResponse> signup(
            @Valid @RequestBody AuthDto.SignupRequest request) {

        // [API-001] AuthService에 회원가입 요청 전달
        // 이메일 및 아이디 중복 확인
        // 비밀번호 BCrypt 해싱 및 신규 회원 정보 저장
        // 회원가입 성공 결과를 공통 API 응답 형식으로 반환
        return ApiResponse.ok(authService.signup(request));
    }
    
    @Operation(summary = "[API-002] 로그인", description = "권한: 전체 · JWT 액세스 토큰 발급 (1시간) · 오류: 401 LOGIN_FAILED, 403 ACCOUNT_SUSPENDED")
    @PostMapping("/login")
    public ApiResponse<AuthDto.LoginResponse> login(
            @Valid @RequestBody AuthDto.LoginRequest request) {

        // [API-002] AuthService에 로그인 요청 전달
        // 이메일, 비밀번호, 회원 상태를 검증하고 JWT 토큰 발급
        // 로그인 성공 결과를 공통 API 응답 형식으로 반환
        return ApiResponse.ok(authService.login(request));
    }

    /**
     * [API-003] 이메일·아이디 중복 확인
     * 이메일 또는 아이디 중 하나를 전달받아
     * 사용 가능 여부를 공통 API 응답 형식으로 반환한다.
     */
    @Operation(
            summary = "[API-003] 이메일·아이디 중복 확인",
            description = "권한: 전체 · ?email= 또는 ?username= 중 하나 · 오류: 400 INVALID_INPUT"
    )
    @GetMapping("/availability")
    public ApiResponse<AuthDto.AvailabilityResponse> checkAvailability(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String username) {

        // [API-003] AuthService에 중복 확인 요청 전달
        // 이메일 또는 아이디의 입력 여부 검증
        // 데이터베이스에서 이메일 또는 아이디의 존재 여부 확인
        // 사용 가능 여부를 공통 API 응답 형식으로 반환
        return ApiResponse.ok(
                authService.checkAvailability(email, username)
        );
    }
}
