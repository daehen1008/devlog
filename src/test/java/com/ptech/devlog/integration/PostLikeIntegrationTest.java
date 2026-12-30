
package com.ptech.devlog.integration;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import com.ptech.devlog.category.entity.Category;
import com.ptech.devlog.member.entity.Member;

/**
 * 통합 테스트 - 시나리오 7 (좋아요 중복 방지)
 * 같은 회원이 같은 글에 좋아요를 두 번 요청하면
 * 두 번째 요청은 409 ALREADY_LIKED,
 * 최종 좋아요 수는 1로 유지된다.
 */
class PostLikeIntegrationTest extends IntegrationTestSupport {

    @Test
    @DisplayName("[시나리오 7] 같은 글에 좋아요를 두 번 요청하면 409이고 좋아요 수는 1로 유지된다")
    void duplicateLike_conflictAndLikeCountRemainsOne() throws Exception {

        // ===== 준비: 작성자, 일반 회원, 카테고리 =====
        Member writer = saveWriter("it_like_writer");
        Member user = saveUser("it_like_user");
        Category category = saveCategory("좋아요 테스트", "it-like");

        String writerToken = login(writer);
        String userToken = login(user);

        // ===== 1. 작성자가 게시글을 발행한다 =====
        ResultActions createResult = postJson(
                "/api/posts", writerToken, """
                {
                    "categoryId": %d,
                    "title": "좋아요 통합 테스트",
                    "content": "좋아요 중복 방지 테스트입니다.",
                    "status": "PUBLISHED"
                }
                """.formatted(category.getId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"));

        Number postIdValue = read(createResult, "$.data.id");
        Long postId = postIdValue.longValue();

        // ===== 2. 최초 좋아요 수를 확인한다 =====
        getJson("/api/posts/" + postId, writerToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.likeCnt").value(0));

        // ===== 3. 일반 회원이 첫 번째 좋아요를 요청한다 =====
        postJson("/api/posts/" + postId + "/likes", userToken, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.liked").value(true))
                .andExpect(jsonPath("$.data.likeCount").value(1));

        // ===== 4. 같은 회원이 두 번째 좋아요를 요청한다 =====
        postJson("/api/posts/" + postId + "/likes", userToken, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_LIKED"));

        // ===== 5. 최종 좋아요 수가 1인지 확인한다 =====
        getJson("/api/posts/" + postId, writerToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.likeCnt").value(1));
    }
}
