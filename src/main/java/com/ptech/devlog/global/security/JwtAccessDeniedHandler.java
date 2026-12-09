
package com.ptech.devlog.global.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.global.response.ApiResponse;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import lombok.RequiredArgsConstructor;
import tools.jackson.databind.ObjectMapper;

/**
 * JWT 접근 권한 부족 처리 클래스
 *
 * - 인증된 사용자의 접근 권한 부족 처리
 * - HTTP 403 상태 코드 반환
 * - 프로젝트 공통 응답 형식(ApiResponse) 유지
 */
@Component
@RequiredArgsConstructor
public class JwtAccessDeniedHandler
        implements AccessDeniedHandler {

    // Java 객체를 JSON 문자열로 변환
    private final ObjectMapper objectMapper;

    /**
     * 인증된 사용자가 접근 권한이 없는
     * API에 요청했을 때 호출되는 메서드
     */
    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException)
            throws IOException, ServletException {

        // 1. 접근 권한 부족 오류 코드 설정
        ErrorCode errorCode = ErrorCode.FORBIDDEN;

        // 2. HTTP 상태 코드 403 설정
        response.setStatus(errorCode.getStatus().value());

        // 3. 응답 형식을 JSON으로 설정
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);

        // 4. 한글 깨짐 방지를 위한 UTF-8 설정
        response.setCharacterEncoding(
                StandardCharsets.UTF_8.name());

        // 5. 기존 프로젝트의 공통 실패 응답 생성
        ApiResponse<Void> apiResponse =
                ApiResponse.fail(errorCode);

        // 6. 응답 객체를 JSON으로 변환하여 반환
        response.getWriter().write(
                objectMapper.writeValueAsString(apiResponse));
    }
}
