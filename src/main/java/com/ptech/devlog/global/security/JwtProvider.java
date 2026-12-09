
package com.ptech.devlog.global.security;

import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import com.ptech.devlog.member.entity.MemberRole;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

/**
 * JWT 토큰 생성 및 검증을 담당하는 공통 보안 클래스
 *
 * - 로그인 성공 시 액세스 토큰 발급
 * - 토큰 서명 및 만료 여부 검증
 * - 정상, 만료, 잘못된 토큰 구분
 * - 토큰에서 회원 번호 및 권한 추출
 */
@Component
public class JwtProvider {

    // JWT 토큰 검증 결과
    public enum TokenStatus {
        VALID,      // 정상 토큰
        EXPIRED,    // 만료된 토큰
        INVALID     // 잘못된 토큰
    }

    // JWT 토큰 서명 및 검증에 사용하는 비밀키
    private final SecretKey secretKey;

    // 액세스 토큰 유효 시간 (밀리초 단위)
    private final long expiration;

    /**
     * application.yaml에 설정된 JWT 비밀키와 유효 시간을 불러옴
     */
    public JwtProvider(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration}") long expiration) {

        // Base64 문자열을 디코딩하여 JWT 서명용 비밀키 생성
        this.secretKey = Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(secret));

        this.expiration = expiration;
    }

    /**
     * [API-002] 로그인 성공 시 JWT 액세스 토큰 생성
     */
    public String generateToken(Long memberId, MemberRole role) {

        // 현재 시간 (토큰 발급 시간)
        Date now = new Date();

        // 토큰 만료 시간 = 현재 시간 + 유효 시간
        Date expiryDate = new Date(now.getTime() + expiration);

        return Jwts.builder()

                // 토큰의 주체: 회원 번호
                .subject(String.valueOf(memberId))

                // 회원 권한 저장 (USER, WRITER, ADMIN)
                .claim("role", role.name())

                // 토큰 발급 시간
                .issuedAt(now)

                // 토큰 만료 시간
                .expiration(expiryDate)

                // HS256 알고리즘과 비밀키를 이용하여 서명
                .signWith(secretKey, Jwts.SIG.HS256)

                // 최종 JWT 문자열 생성
                .compact();
    }

    /**
     * JWT 토큰의 검증 결과 반환
     * 정상, 만료, 잘못된 토큰을 구분한다.
     */
    public TokenStatus getTokenStatus(String token) {

        try {
            parseClaims(token);

            return TokenStatus.VALID;

        } catch (ExpiredJwtException e) {

            // 토큰의 유효 시간이 만료된 경우
            return TokenStatus.EXPIRED;

        } catch (JwtException | IllegalArgumentException e) {

            // 위조되었거나 형식이 잘못된 토큰
            return TokenStatus.INVALID;
        }
    }

    /**
     * JWT 토큰의 서명 및 만료 여부 검증
     * 기존 인증 필터와의 호환성을 위해 유지
     */
    public boolean validateToken(String token) {

        return getTokenStatus(token) == TokenStatus.VALID;
    }

    /**
     * JWT 토큰에서 회원 번호 추출
     */
    public Long getMemberId(String token) {

        return Long.valueOf(
                parseClaims(token).getSubject());
    }

    /**
     * JWT 토큰에서 회원 권한 추출
     */
    public MemberRole getRole(String token) {

        return MemberRole.valueOf(
            parseClaims(token).get("role", String.class));
    }
    /**
     * 로그인 응답에 사용할 토큰 유효 시간 반환
     * 밀리초를 초 단위로 변환 (3600000ms → 3600초)
     */
    public long getExpiresIn() {

        return expiration / 1000;
    }

    /**
     * JWT 서명을 검증하고 토큰 내부 정보(Claims)를 반환
     */
    private Claims parseClaims(String token) {

        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
