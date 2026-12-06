package com.ptech.devlog.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Spring Security 설정 (임시)
 *
 * 지금은 뼈대 단계라 모든 요청을 허용(permitAll)함
 * → Swagger와 화면을 로그인 없이 바로 확인 가능
 *
 * TODO: JWT 구현 단계에서
 *  1) JwtAuthenticationFilter 추가
 *  2) URL별 권한 설정 (/api/admin/** → ADMIN, 글쓰기 → WRITER 등)
 *  3) 인증·인가 실패 시 공통 응답 형식으로 내려주는 EntryPoint / AccessDeniedHandler 추가
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // REST API + JWT 방식이라 CSRF, 폼 로그인, HTTP Basic은 사용 안 함
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                // 세션을 만들지 않음 (로그인 상태는 JWT 토큰으로 판단)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 임시: 모든 요청 허용
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll());

        return http.build();
    }

    /** 비밀번호 암호화 (회원가입 시 저장, 로그인 시 비교에 사용) */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
