
package com.ptech.devlog.global.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.global.response.ApiResponse;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;

/**
 * JWT 인증 실패 처리 클래스
 *
 * - 로그인하지 않은 사용자의 접근 처리
 * - 잘못된 JWT 토큰 처리
 * - 만료된 JWT 토큰 처리
 * - HTTP 401 상태 코드 반환
 * - 프로젝트 공통 응답 형식(ApiResponse) 유지
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationEntryPoint
        implements AuthenticationEntryPoint {

    // Java 객체를 JSON 문자열로 변환
    private final ObjectMapper objectMapper;

    /**
     * 인증이 필요한 API에 인증되지 않은 사용자가
     * 접근했을 때 호출되는 메서드
     */
    @Override
    public void commence(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException)
            throws IOException, ServletException {

        // 1. 기본 인증 실패 오류 코드 설정
        ErrorCode errorCode = ErrorCode.UNAUTHORIZED;

        // 2. JWT 인증 필터에서 전달한 오류 정보 조회
        Object jwtError = request.getAttribute(
                JwtAuthenticationFilter.JWT_ERROR_ATTRIBUTE);

        // 3. 토큰 만료 여부 확인
        if (jwtError == ErrorCode.TOKEN_EXPIRED) {
            errorCode = ErrorCode.TOKEN_EXPIRED;
        }

        // 4. HTTP 상태 코드 401 설정
        response.setStatus(errorCode.getStatus().value());

        // 5. 응답 형식을 JSON으로 설정
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        // 6. 한글 깨짐 방지를 위한 UTF-8 설정
        response.setCharacterEncoding(
                StandardCharsets.UTF_8.name());

        // 7. 기존 프로젝트의 공통 실패 응답 생성
        ApiResponse<Void> apiResponse =
                ApiResponse.fail(errorCode);

        // 8. 응답 객체를 JSON으로 변환하여 반환
        response.getWriter().write(
                objectMapper.writeValueAsString(apiResponse));
    }
}
