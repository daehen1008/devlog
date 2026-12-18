package com.ptech.devlog.integration;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ptech.devlog.member.entity.Member;

/**
 * 통합 테스트 - 시나리오 11 (회원 정지·해제)
 * 관리자가 회원을 정지하면 로그인이 막히고, 해제하면 다시 로그인할 수 있다
 */
class MemberSuspendIntegrationTest extends IntegrationTestSupport {

    @Test
    @DisplayName("[시나리오 11] 정지된 회원은 로그인할 수 없고, 해제하면 다시 로그인할 수 있다")
    void suspendAndActivate_member_loginBlockedThenAllowed() throws Exception {
        // ===== 준비: 관리자 1명, 일반 회원 1명 =====
        Member admin = saveAdmin("it_admin");
        Member user = saveUser("it_user");

        String adminToken = login(admin);
        String userToken = login(user);       // 정지되기 전에는 로그인이 된다

        // ===== 1. 관리자가 회원을 정지한다 =====
        patchJson("/api/admin/members/" + user.getId() + "/status", adminToken, """
                { "status": "SUSPENDED" }
                """)
                .andExpect(status().isOk());

        // ===== 2. 정지된 회원이 로그인하면 403으로 막힌다 =====
        postJson("/api/auth/login", null, """
                { "email": "%s", "password": "%s" }
                """.formatted(user.getEmail(), PASSWORD))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_SUSPENDED"));

        // ===== 3. 정지되기 전에 받아둔 토큰도 쓸 수 없다 =====
        getJson("/api/members/me", userToken)
                .andExpect(status().isUnauthorized());

        // ===== 4. 관리자가 정지를 해제한다 =====
        patchJson("/api/admin/members/" + user.getId() + "/status", adminToken, """
                { "status": "ACTIVE" }
                """)
                .andExpect(status().isOk());

        // ===== 5. 다시 로그인해서 내 정보를 볼 수 있다 =====
        String newToken = login(user);

        getJson("/api/members/me", newToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("it_user"));
    }
}
