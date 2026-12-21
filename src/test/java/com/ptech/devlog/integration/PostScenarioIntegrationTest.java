package com.ptech.devlog.integration;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ptech.devlog.category.entity.Category;
import com.ptech.devlog.member.entity.Member;

/**
 * 통합 테스트 - 게시글 시나리오 (1, 3, 5, 6, 12)
 * 피드는 다른 데이터와 섞이지 않게 username(블로그 글 목록) 조건으로 확인한다
 */
class PostScenarioIntegrationTest extends IntegrationTestSupport {

    @Test
    @DisplayName("[시나리오 1] 작성자가 글을 발행하고 회원이 댓글을 달면, 피드에 그 글이 나오고 댓글 수가 1이 된다")
    void createPost_thenComment_feedShowsCommentCount() throws Exception {
        // ===== 준비 =====
        Member writer = saveWriter("it_s1_writer");
        Member user = saveUser("it_s1_user");
        Category category = saveCategory("통합시나리오1", "it-s1");
        String writerToken = login(writer);
        String userToken = login(user);

        // ===== 1. 작성자가 글을 발행한다 =====
        long postId = createPost(writerToken, category.getId(), "시나리오1 글", "PUBLISHED");

        // ===== 2. 회원이 댓글을 단다 =====
        postJson("/api/posts/" + postId + "/comments", userToken, """
                { "content": "시나리오1 댓글" }
                """)
                .andExpect(status().isCreated());

        // ===== 3. 피드에 글이 나오고 댓글 수가 반영된다 =====
        getJson("/api/posts?username=it_s1_writer", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].id").value((int) postId))
                .andExpect(jsonPath("$.data.content[0].commentCnt").value(1));

        // ===== 4. 글 상세에서도 댓글 수가 같다 =====
        getJson("/api/posts/" + postId, userToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.commentCnt").value(1));
    }

    @Test
    @DisplayName("[시나리오 3] 임시저장 글은 다른 사람에게 피드·상세 모두 안 보이고, 발행하면 보인다")
    void draft_thenPublish_visibleAfterPublish() throws Exception {
        Member writer = saveWriter("it_s3_writer");
        Member user = saveUser("it_s3_user");
        Category category = saveCategory("통합시나리오3", "it-s3");
        String writerToken = login(writer);
        String userToken = login(user);

        // ===== 1. 임시저장 =====
        long postId = createPost(writerToken, category.getId(), "시나리오3 글", "DRAFT");

        // ===== 2. 다른 회원에게는 피드에 없고 상세는 404 =====
        getJson("/api/posts?username=it_s3_writer", userToken)
                .andExpect(jsonPath("$.data.totalElements").value(0));
        getJson("/api/posts/" + postId, userToken)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("POST_NOT_FOUND"));

        // ===== 3. 작성자 본인은 상세를 볼 수 있다 =====
        getJson("/api/posts/" + postId, writerToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DRAFT"));

        // ===== 4. 발행 =====
        patchJson("/api/posts/" + postId + "/status", writerToken, """
                { "status": "PUBLISHED" }
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PUBLISHED"))
                .andExpect(jsonPath("$.data.publishedAt").isNotEmpty());

        // ===== 5. 이제 피드와 상세에서 보인다 =====
        getJson("/api/posts?username=it_s3_writer", userToken)
                .andExpect(jsonPath("$.data.totalElements").value(1));
        getJson("/api/posts/" + postId, userToken)
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("[시나리오 5] 다른 작성자의 글을 수정하면 403 FORBIDDEN이고 글은 그대로다")
    void updateOthersPost_forbidden() throws Exception {
        Member writer1 = saveWriter("it_s5_writer1");
        Member writer2 = saveWriter("it_s5_writer2");
        Category category = saveCategory("통합시나리오5", "it-s5");
        String writer1Token = login(writer1);
        String writer2Token = login(writer2);

        long postId = createPost(writer1Token, category.getId(), "원래 제목", "PUBLISHED");

        putJson("/api/posts/" + postId, writer2Token, """
                { "title": "남이 바꾼 제목", "content": "본문" }
                """)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        getJson("/api/posts/" + postId, writer1Token)
                .andExpect(jsonPath("$.data.title").value("원래 제목"));
    }

    @Test
    @DisplayName("[시나리오 6] 일반 회원(USER)이 글을 작성하면 403 FORBIDDEN")
    void userCreatesPost_forbidden() throws Exception {
        Member user = saveUser("it_s6_user");
        Category category = saveCategory("통합시나리오6", "it-s6");
        String userToken = login(user);

        postJson("/api/posts", userToken, """
                { "categoryId": %d, "title": "회원 글", "content": "본문", "status": "PUBLISHED" }
                """.formatted(category.getId()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        getJson("/api/posts?username=it_s6_user", null)
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @Test
    @DisplayName("[시나리오 12] 관리자가 글을 숨기면 피드에서 빠지고 상세는 404, 관리자 목록에는 hidden=true로 보이며 해제하면 다시 보인다")
    void adminHidesPost_thenUnhides() throws Exception {
        Member writer = saveWriter("it_s12_writer");
        Member user = saveUser("it_s12_user");
        Member admin = saveAdmin("it_s12_admin");
        Category category = saveCategory("통합시나리오12", "it-s12");
        String writerToken = login(writer);
        String userToken = login(user);
        String adminToken = login(admin);

        long postId = createPost(writerToken, category.getId(), "시나리오12숨김테스트", "PUBLISHED");

        // ===== 1. 관리자가 숨긴다 =====
        patchJson("/api/admin/posts/" + postId + "/hidden", adminToken, """
                { "hidden": true }
                """)
                .andExpect(status().isOk());

        // ===== 2. 회원에게는 피드에서 빠지고 상세는 404 =====
        getJson("/api/posts?username=it_s12_writer", userToken)
                .andExpect(jsonPath("$.data.totalElements").value(0));
        getJson("/api/posts/" + postId, userToken)
                .andExpect(status().isNotFound());

        // ===== 3. 관리자 글 목록에는 hidden = true로 보인다 =====
        getJson("/api/admin/posts?keyword=시나리오12숨김테스트", adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].postId").value((int) postId))
                .andExpect(jsonPath("$.data.content[0].hidden").value(true));

        // ===== 4. 숨김을 해제하면 다시 보인다 =====
        patchJson("/api/admin/posts/" + postId + "/hidden", adminToken, """
                { "hidden": false }
                """)
                .andExpect(status().isOk());

        getJson("/api/posts?username=it_s12_writer", userToken)
                .andExpect(jsonPath("$.data.totalElements").value(1));
        getJson("/api/posts/" + postId, userToken)
                .andExpect(status().isOk());
    }

    // ===================================================
    // 도우미
    // ===================================================

    /** 글 작성 API를 호출하고 새 글 번호를 돌려준다 */
    private long createPost(String token, Long categoryId, String title, String postStatus) throws Exception {
        var result = postJson("/api/posts", token, """
                { "categoryId": %d, "title": "%s", "content": "통합 테스트 본문", "status": "%s" }
                """.formatted(categoryId, title, postStatus))
                .andExpect(status().isCreated());
        Number id = read(result, "$.data.id");
        return id.longValue();
    }
}
