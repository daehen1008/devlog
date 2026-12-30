package com.ptech.devlog.integration;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ptech.devlog.member.entity.Member;

/**
 * 통합 테스트 - 인증·권한 (시나리오 10 + 관리자 권한)
 * 다른 시나리오를 작성할 때 참고하는 예시
 */
class SecurityIntegrationTest extends IntegrationTestSupport {

    @Test
    @DisplayName("[시나리오 10] 토큰 없이 글을 작성하면 401 UNAUTHORIZED로 응답한다")
    void createPost_withoutToken_unauthorized() throws Exception {
        // when & then
        postJson("/api/posts", null, """
                { "title": "제목", "content": "본문", "status": "DRAFT" }
                """)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @DisplayName("로그인해서 받은 토큰으로 내 정보를 조회할 수 있다")
    void getMyInfo_withToken_success() throws Exception {
        // given
        Member user = saveUser("it_user");
        String token = login(user);

        // when & then
        getJson("/api/members/me", token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("it_user"))
                .andExpect(jsonPath("$.data.role").value("USER"));
    }

    @Test
    @DisplayName("일반 회원이 관리자 API를 호출하면 403 FORBIDDEN으로 응답한다")
    void adminApi_byUser_forbidden() throws Exception {
        // given
        String token = login(saveUser("it_user"));

        // when & then
        getJson("/api/admin/members", token)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    @DisplayName("관리자는 관리자 API를 호출할 수 있다")
    void adminApi_byAdmin_success() throws Exception {
        // given
        String token = login(saveAdmin("it_admin"));

        // when & then
        getJson("/api/admin/members?keyword=it_admin", token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].username").value("it_admin"));
    }
}
