
package com.ptech.devlog.global.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.http.HttpMethod;

import com.ptech.devlog.global.security.JwtAccessDeniedHandler;
import com.ptech.devlog.global.security.JwtAuthenticationEntryPoint;
import com.ptech.devlog.global.security.JwtAuthenticationFilter;
import com.ptech.devlog.global.security.JwtProvider;
import com.ptech.devlog.member.repository.MemberRepository;

/**
 * Spring Security 설정
 *
 * - JWT 기반 사용자 인증
 * - 세션을 사용하지 않는 인증 방식
 * - JWT 인증 필터 등록
 * - 401 인증 실패 및 403 권한 부족 처리
 * - 비밀번호 BCrypt 암호화
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtProvider jwtProvider,
            MemberRepository memberRepository,
            JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint,
            JwtAccessDeniedHandler jwtAccessDeniedHandler)
            throws Exception {

        // 1. JWT 인증 필터 생성
        JwtAuthenticationFilter jwtAuthenticationFilter =
                new JwtAuthenticationFilter(
                        jwtProvider,
                        memberRepository
                );

        http
            // 2. REST API + JWT 방식에서 사용하지 않는 기능 비활성화
            .csrf(AbstractHttpConfigurer::disable)
            .formLogin(AbstractHttpConfigurer::disable)
            .httpBasic(AbstractHttpConfigurer::disable)

            // 3. 서버에 로그인 세션을 저장하지 않음
            .sessionManagement(session ->
                    session.sessionCreationPolicy(
                            SessionCreationPolicy.STATELESS))

            // 4. JWT 인증 필터 등록
            .addFilterBefore(
                    jwtAuthenticationFilter,
                    UsernamePasswordAuthenticationFilter.class)

            // 5. 인증 및 인가 실패 시 공통 오류 응답 처리
            .exceptionHandling(exception -> exception

                    // 인증 실패: HTTP 401
                    .authenticationEntryPoint(
                            jwtAuthenticationEntryPoint)

                    // 권한 부족: HTTP 403
                    .accessDeniedHandler(
                            jwtAccessDeniedHandler)
            )

         // 6. URL 및 HTTP 요청 방식별 접근 권한 설정
            .authorizeHttpRequests(auth -> auth

                // 6-1. Swagger API 문서 접근 허용
                .requestMatchers(
                    "/swagger-ui.html",
                    "/swagger-ui/**",
                    "/v3/api-docs/**"
                ).permitAll()

                // 6-2. 회원가입 및 로그인은 비로그인 사용자도 허용
                .requestMatchers(HttpMethod.POST,
                    "/api/auth/signup",
                    "/api/auth/login"
                ).permitAll()

                // 6-3. 이메일 및 아이디 중복 확인 허용
                .requestMatchers(HttpMethod.GET,
                    "/api/auth/availability"
                ).permitAll()

             // 6-4. 관리자 전용 API
                .requestMatchers("/api/admin/**")
                    .hasRole("ADMIN")

                // 관리자 게시글 숨김 및 숨김 해제
                .requestMatchers(HttpMethod.PATCH,
                    "/api/posts/*/hide"
                ).hasRole("ADMIN")

                // 6-5. 공개 게시글 및 블로그 조회 허용
                .requestMatchers(HttpMethod.GET,
                    "/api/posts",
                    "/api/posts/*",
                    "/api/posts/*/comments",
                    "/api/blogs/*",
                    "/api/categories"
                ).permitAll()

                // 6-6. 작성자 및 관리자 전용 API
                .requestMatchers(HttpMethod.POST,
                    "/api/posts"
                ).hasAnyRole("WRITER", "ADMIN")

                .requestMatchers(HttpMethod.PUT,
                    "/api/posts/*"
                ).hasAnyRole("WRITER", "ADMIN")

                .requestMatchers(HttpMethod.DELETE,
                    "/api/posts/*"
                ).hasAnyRole("WRITER", "ADMIN")

                .requestMatchers(HttpMethod.PATCH,
                    "/api/posts/*/status"
                ).hasAnyRole("WRITER", "ADMIN")

             // [API-016] 내 글 관리 목록은 작성자 및 관리자 접근 가능
                .requestMatchers(HttpMethod.GET,
                    "/api/members/me/posts"
                ).hasAnyRole("WRITER", "ADMIN")

                // 6-7. 나머지 API는 로그인한 회원만 접근 가능
                .requestMatchers("/api/**").authenticated()

                // 6-8. 일반 웹페이지 및 정적 리소스 접근 허용
                .anyRequest().permitAll()
            );

        return http.build();
    }

    /**
     * 비밀번호 암호화
     * 회원가입 시 저장, 로그인 시 비교에 사용
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
