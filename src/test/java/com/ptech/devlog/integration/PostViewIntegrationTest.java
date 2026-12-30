
package com.ptech.devlog.integration;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import com.ptech.devlog.category.entity.Category;
import com.ptech.devlog.member.entity.Member;

/**
 * 통합 테스트 - 시나리오 8 (조회수 중복 방지)
 * 같은 회원이 같은 글을 하루에 세 번 조회하더라도
 * 조회수는 한 번만 증가한다.
 */
class PostViewIntegrationTest extends IntegrationTestSupport {

    @Test
    @DisplayName("[시나리오 8] 같은 회원이 같은 글을 세 번 조회해도 조회수는 1만 증가한다")
    void duplicateView_viewCountIncreasesOnlyOnce() throws Exception {

        // ===== 준비: 작성자, 일반 회원, 카테고리 =====
        Member writer = saveWriter("it_view_writer");
        Member user = saveUser("it_view_user");
        Category category = saveCategory("조회수 테스트", "it-view");

        String writerToken = login(writer);
        String userToken = login(user);

        // ===== 1. 작성자가 게시글을 발행한다 =====
        ResultActions createResult = postJson(
                "/api/posts", writerToken, """
                {
                    "categoryId": %d,
                    "title": "조회수 통합 테스트",
                    "content": "조회수 중복 방지 테스트입니다.",
                    "status": "PUBLISHED"
                }
                """.formatted(category.getId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"));

        Number postIdValue = read(createResult, "$.data.id");
        Long postId = postIdValue.longValue();

        // ===== 2. 최초 조회수가 0인지 확인한다 =====
        getJson("/api/posts/" + postId, writerToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.viewCnt").value(0));

        // ===== 3. 일반 회원이 첫 번째 조회를 한다 =====
        getJson("/api/posts/" + postId, userToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.viewCnt").value(1));

        // ===== 4. 같은 회원이 두 번째 조회를 한다 =====
        getJson("/api/posts/" + postId, userToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.viewCnt").value(1));

        // ===== 5. 같은 회원이 세 번째 조회를 한다 =====
        getJson("/api/posts/" + postId, userToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.viewCnt").value(1));

        // ===== 6. 최종 조회수가 1인지 확인한다 =====
        getJson("/api/posts/" + postId, writerToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.viewCnt").value(1));
    }
}
