
package com.ptech.devlog.global.security;

import java.io.IOException;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.global.security.JwtProvider.TokenStatus;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberStatus;
import com.ptech.devlog.member.repository.MemberRepository;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import lombok.RequiredArgsConstructor;

/**
 * JWT 인증 필터
 *
 * - 요청 헤더에서 JWT 토큰 추출
 * - JWT 토큰의 유효성 검증
 * - 만료된 토큰과 잘못된 토큰 구분
 * - DB에서 현재 회원 상태 및 권한 확인
 * - Spring Security에 인증 정보 등록
 */
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    // 인증 실패 정보를 전달하기 위한 요청 속성 이름
    public static final String JWT_ERROR_ATTRIBUTE = "jwtError";

    // JWT 토큰 생성 및 검증 담당
    private final JwtProvider jwtProvider;

    // 데이터베이스 회원 조회 담당
    private final MemberRepository memberRepository;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain)
            throws ServletException, IOException {

        // 1. 요청 헤더에서 JWT 토큰 추출
        String token = resolveToken(request);

        // 2. 토큰이 존재하고 아직 인증되지 않은 경우
        if (token != null
                && SecurityContextHolder.getContext()
                        .getAuthentication() == null) {

            // 3. JWT 토큰 상태 확인
            TokenStatus tokenStatus =
                    jwtProvider.getTokenStatus(token);

            // 4. 만료된 토큰 처리
            if (tokenStatus == TokenStatus.EXPIRED) {

                request.setAttribute(
                        JWT_ERROR_ATTRIBUTE,
                        ErrorCode.TOKEN_EXPIRED);

            // 5. 잘못된 토큰 처리
            } else if (tokenStatus == TokenStatus.INVALID) {

                request.setAttribute(
                        JWT_ERROR_ATTRIBUTE,
                        ErrorCode.UNAUTHORIZED);

            // 6. 정상 토큰 인증 처리
            } else if (tokenStatus == TokenStatus.VALID) {

                Long memberId = null;

                try {
                    // JWT 토큰에서 회원 번호 추출
                    memberId = jwtProvider.getMemberId(token);

                } catch (ExpiredJwtException e) {

                    // 회원 번호 추출 중 토큰이 만료된 경우
                    request.setAttribute(
                            JWT_ERROR_ATTRIBUTE,
                            ErrorCode.TOKEN_EXPIRED);

                } catch (JwtException | IllegalArgumentException e) {

                    // 토큰 또는 회원 번호가 올바르지 않은 경우
                    request.setAttribute(
                            JWT_ERROR_ATTRIBUTE,
                            ErrorCode.UNAUTHORIZED);
                }

                if (memberId != null) {

                    // 7. 데이터베이스에서 회원 정보 조회
                    Member member = memberRepository.findById(memberId)
                            .orElse(null);

                    // 8. 존재하는 정상 회원만 인증 허용
                    if (member != null
                            && member.getStatus() == MemberStatus.ACTIVE) {

                        // 9. DB에 저장된 현재 회원 권한 설정
                        SimpleGrantedAuthority authority =
                                new SimpleGrantedAuthority(
                                        "ROLE_" + member.getRole().name());

                        // 10. Spring Security 인증 객체 생성
                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(
                                        member.getId(),
                                        null,
                                        List.of(authority)
                                );

                        // 11. 요청 관련 정보 등록
                        authentication.setDetails(
                                new WebAuthenticationDetailsSource()
                                        .buildDetails(request));

                        // 12. SecurityContext에 인증 정보 저장
                        SecurityContextHolder.getContext()
                                .setAuthentication(authentication);

                    } else {

                        // 존재하지 않거나 정상 상태가 아닌 회원
                        request.setAttribute(
                                JWT_ERROR_ATTRIBUTE,
                                ErrorCode.UNAUTHORIZED);
                    }
                }
            }
        }

        // 13. 다음 필터 또는 Controller로 요청 전달
        filterChain.doFilter(request, response);
    }

    /**
     * Authorization 헤더에서 Bearer JWT 토큰 추출
     */
    private String resolveToken(HttpServletRequest request) {

        String bearerToken = request.getHeader("Authorization");

        if (bearerToken != null
                && bearerToken.startsWith("Bearer ")) {

            return bearerToken.substring(7);
        }

        return null;
    }
}
