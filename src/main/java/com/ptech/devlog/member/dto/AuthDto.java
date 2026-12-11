
package com.ptech.devlog.member.dto;

import com.ptech.devlog.member.entity.MemberRole;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 인증 API DTO (API-001 ~ 003) */
public class AuthDto {

    private AuthDto() {
    }

    /** 이메일 형식 검증 공통 정규식 */
    private static final String EMAIL_PATTERN =
            "^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(?:\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}$";

    /** [API-001] 회원가입 요청 */
    public record SignupRequest(

            // 이메일 필수 입력 및 형식 검증
            @NotBlank(message = "이메일은 필수입니다.")
            @Email(message = "이메일 형식이 올바르지 않습니다.")
            @Pattern(
                    regexp = EMAIL_PATTERN,
                    message = "이메일 형식이 올바르지 않습니다."
            )
            @Size(max = 100, message = "이메일은 100자 이하입니다.")
            String email,

            // 비밀번호 유효성 검증
            @NotBlank(message = "비밀번호는 필수입니다.")
            @Pattern(
                    regexp = "^(?=.*[A-Za-z])(?=.*\\d)(?=.*[^A-Za-z\\d]).{8,20}$",
                    message = "비밀번호는 8~20자, 영문·숫자·특수문자를 포함해야 합니다."
            )
            String password,

            // 아이디 유효성 검증
            @NotBlank(message = "아이디는 필수입니다.")
            @Pattern(
                    regexp = "^[a-z0-9_]{4,20}$",
                    message = "아이디는 영문 소문자·숫자·_ 4~20자입니다."
            )
            String username,

            // 닉네임 유효성 검증
            @NotBlank(message = "닉네임은 필수입니다.")
            @Size(min = 2, max = 20, message = "닉네임은 2~20자입니다.")
            String nickname) {

    }

    /** [API-001] 회원가입 응답 */
    public record SignupResponse(
            Long memberId,
            String username) {

    }

    /** [API-002] 로그인 요청 */
    public record LoginRequest(

            // 이메일 필수 입력 및 형식 검증
            @NotBlank(message = "이메일은 필수입니다.")
            @Email(message = "이메일 형식이 올바르지 않습니다.")
            @Pattern(
                    regexp = EMAIL_PATTERN,
                    message = "이메일 형식이 올바르지 않습니다."
            )
            @Size(max = 100, message = "이메일은 100자 이하입니다.")
            String email,

            // 비밀번호 필수 입력 검증
            @NotBlank(message = "비밀번호는 필수입니다.")
            String password) {

    }

    /** [API-002] 로그인 응답 */
    public record LoginResponse(
            String accessToken,
            String tokenType,
            long expiresIn,
            LoginMember member) {

    }

    /** 로그인 응답에 들어가는 회원 정보 */
    public record LoginMember(
            Long memberId,
            String username,
            String nickname,
            MemberRole role) {

    }

    /** [API-003] 이메일·아이디 중복 확인 응답 */
    public record AvailabilityResponse(
            boolean available) {

    }

}
