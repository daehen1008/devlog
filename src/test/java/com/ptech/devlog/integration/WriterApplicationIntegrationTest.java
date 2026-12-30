package com.ptech.devlog.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import com.ptech.devlog.global.security.JwtProvider;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberRole;

/**
 * 통합 테스트 - 시나리오 2 (작성자 신청·승인)
 * 일반 회원이 작성자 신청 후 관리자에게 승인받으면,
 * 재로그인 시 JWT의 권한이 USER에서 WRITER로 변경된다
 */
class WriterApplicationIntegrationTest extends IntegrationTestSupport {

    @Autowired
    private JwtProvider jwtProvider;

    @Test
    @DisplayName("[시나리오 2] 작성자 신청 승인 후 재로그인하면 JWT 권한이 WRITER로 변경된다")
    void approveWriterApplication_roleChangedAfterLogin() throws Exception {

        // ===== 준비: 관리자 1명 =====
        Member admin = saveAdmin("it_writer_admin");
        String adminToken = login(admin);

        String email = "it_writer_user@it.test";
        String username = "it_writer_user";

        // ===== 1. 일반 회원이 회원가입한다 =====
        ResultActions signupResult = postJson("/api/auth/signup", null, """
                {
                    "email": "%s",
                    "password": "%s",
                    "username": "%s",
                    "nickname": "%s"
                }
                """.formatted(email, PASSWORD, username, username))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.username").value(username));

        Number memberIdValue = read(signupResult, "$.data.memberId");
        Long memberId = memberIdValue.longValue();

        // ===== 2. 일반 회원으로 로그인한다 =====
        String userToken = login(email, PASSWORD);

        assertEquals(MemberRole.USER, jwtProvider.getRole(userToken));
        assertEquals(memberId, jwtProvider.getMemberId(userToken));

        // ===== 3. 일반 회원이 작성자 신청을 한다 =====
        postJson("/api/members/me/writer-application", userToken, """
                { "reason": "개발 기술 블로그를 작성하고 싶습니다." }
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PENDING"));

        // ===== 4. 관리자가 작성자 신청을 승인한다 =====
        patchJson("/api/admin/writer-applications/" + memberId, adminToken, """
                { "status": "APPROVED" }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.memberId").value(memberId))
                .andExpect(jsonPath("$.data.writerApplyStatus").value("APPROVED"))
                .andExpect(jsonPath("$.data.role").value("WRITER"));

        // ===== 5. 승인된 회원이 다시 로그인한다 =====
        String newToken = login(email, PASSWORD);

        // 기존 JWT의 권한은 USER로 유지된다
        assertEquals(MemberRole.USER, jwtProvider.getRole(userToken));

        // 새로 발급된 JWT의 권한은 WRITER로 변경된다
        assertEquals(MemberRole.WRITER, jwtProvider.getRole(newToken));
        assertEquals(memberId, jwtProvider.getMemberId(newToken));

        // ===== 6. 내 정보에서 작성자 권한과 승인 상태를 확인한다 =====
        getJson("/api/members/me", newToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value(username))
                .andExpect(jsonPath("$.data.role").value("WRITER"))
                .andExpect(jsonPath("$.data.writerApplyStatus").value("APPROVED"));
    }
}