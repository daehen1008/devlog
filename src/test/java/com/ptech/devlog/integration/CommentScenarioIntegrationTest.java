package com.ptech.devlog.integration;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ptech.devlog.category.entity.Category;
import com.ptech.devlog.member.entity.Member;

/**
 * 통합 테스트 - 댓글 시나리오 (1, 4, 9 중 댓글 목록 부분)
 *
 * 댓글 목록(API-201)이 아직 구현되지 않아서(컨트롤러가 data: null 반환),
 * 목록을 확인하는 테스트는 @Disabled로 두었다. API-201 구현 후 @Disabled를 지우고 실행한다.
 * 목록 없이 확인할 수 있는 부분(대댓글 깊이 제한, 관리자 숨김)은 지금 실행된다.
 */
class CommentScenarioIntegrationTest extends IntegrationTestSupport {

    // ===================================================
    // 시나리오 4: 댓글 → 대댓글
    // ===================================================

    @Test
    @DisplayName("[시나리오 4] 댓글에는 대댓글을 달 수 있지만, 대댓글에 답글을 달면 400 REPLY_DEPTH_EXCEEDED")
    void reply_depthLimited() throws Exception {
        Fixture f = publishedPostWithUsers("s4");

        long commentId = createComment(f.userToken, f.postId, "부모 댓글", null);
        long replyId = createComment(f.writerToken, f.postId, "대댓글", commentId);

        postJson("/api/posts/" + f.postId + "/comments", f.userToken, """
                { "content": "대댓글의 답글", "parentId": %d }
                """.formatted(replyId))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("REPLY_DEPTH_EXCEEDED"));

        // 실패한 답글은 댓글 수에 안 들어간다 (댓글 1 + 대댓글 1)
        getJson("/api/posts/" + f.postId, f.userToken)
                .andExpect(jsonPath("$.data.commentCnt").value(2));
    }

    @Test
    @Disabled("API-201 댓글 목록 미구현 - 구현 후 활성화")
    @DisplayName("[시나리오 4] 댓글 목록에서 대댓글이 부모 댓글의 replies 안에 나온다")
    void reply_listedUnderParent() throws Exception {
        Fixture f = publishedPostWithUsers("s4list");

        long commentId = createComment(f.userToken, f.postId, "부모 댓글", null);
        createComment(f.writerToken, f.postId, "대댓글", commentId);

        getJson("/api/posts/" + f.postId + "/comments", f.userToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].commentId").value((int) commentId))
                .andExpect(jsonPath("$.data.content[0].replies.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].replies[0].content").value("대댓글"));
    }

    @Test
    @DisplayName("[시나리오 4] 다른 글의 댓글을 부모로 지정하면 400 INVALID_INPUT")
    void reply_parentOfOtherPost_invalid() throws Exception {
        Fixture f = publishedPostWithUsers("s4other");
        long otherPostId = createPost(f.writerToken, f.categoryId, "다른 글");
        long otherComment = createComment(f.userToken, otherPostId, "다른 글의 댓글", null);

        postJson("/api/posts/" + f.postId + "/comments", f.userToken, """
                { "content": "엉뚱한 부모", "parentId": %d }
                """.formatted(otherComment))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));
    }

    // ===================================================
    // 시나리오 9: 댓글 → 관리자 숨김
    // ===================================================

    @Test
    @DisplayName("[시나리오 9] 관리자가 댓글을 숨기면 관리자 댓글 목록에 hidden=true로 보이고, 해제하면 false로 돌아온다")
    void adminHidesComment_adminList() throws Exception {
        Fixture f = publishedPostWithUsers("s9");
        Member admin = saveAdmin("it_s9_admin");
        String adminToken = login(admin);

        long commentId = createComment(f.userToken, f.postId, "시나리오9숨김댓글", null);

        patchJson("/api/admin/comments/" + commentId + "/hidden", adminToken, """
                { "hidden": true }
                """)
                .andExpect(status().isOk());

        getJson("/api/admin/comments?keyword=시나리오9숨김댓글", adminToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].commentId").value((int) commentId))
                .andExpect(jsonPath("$.data.content[0].hidden").value(true));

        patchJson("/api/admin/comments/" + commentId + "/hidden", adminToken, """
                { "hidden": false }
                """)
                .andExpect(status().isOk());

        getJson("/api/admin/comments?keyword=시나리오9숨김댓글", adminToken)
                .andExpect(jsonPath("$.data.content[0].hidden").value(false));
    }

    @Test
    @DisplayName("[시나리오 9] 일반 회원이 댓글 숨김 API를 호출하면 403 FORBIDDEN")
    void userHidesComment_forbidden() throws Exception {
        Fixture f = publishedPostWithUsers("s9user");
        long commentId = createComment(f.userToken, f.postId, "숨김 시도 댓글", null);

        patchJson("/api/admin/comments/" + commentId + "/hidden", f.userToken, """
                { "hidden": true }
                """)
                .andExpect(status().isForbidden());
    }

    @Test
    @Disabled("API-201 댓글 목록 미구현 - 구현 후 활성화")
    @DisplayName("[시나리오 9] 숨긴 댓글은 댓글 목록에서 숨김 문구로 바뀐다")
    void adminHidesComment_listShowsHiddenText() throws Exception {
        Fixture f = publishedPostWithUsers("s9list");
        Member admin = saveAdmin("it_s9list_admin");
        String adminToken = login(admin);
        long commentId = createComment(f.userToken, f.postId, "숨겨질 댓글", null);

        patchJson("/api/admin/comments/" + commentId + "/hidden", adminToken, """
                { "hidden": true }
                """)
                .andExpect(status().isOk());

        getJson("/api/posts/" + f.postId + "/comments", f.userToken)
                .andExpect(jsonPath("$.data.content[0].content").value("관리자에 의해 숨겨진 댓글입니다."));
    }

    // ===================================================
    // 시나리오 1 중 댓글 목록 부분
    // ===================================================

    @Test
    @Disabled("API-201 댓글 목록 미구현 - 구현 후 활성화")
    @DisplayName("[시나리오 1] 등록한 댓글이 댓글 목록에 나온다")
    void createComment_listed() throws Exception {
        Fixture f = publishedPostWithUsers("s1list");
        createComment(f.userToken, f.postId, "시나리오1 댓글", null);

        getJson("/api/posts/" + f.postId + "/comments", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.content[0].content").value("시나리오1 댓글"));
    }

    // ===================================================
    // 도우미
    // ===================================================

    /** 작성자·회원·카테고리를 만들고 작성자가 글 하나를 발행한 상태 */
    private Fixture publishedPostWithUsers(String key) throws Exception {
        Member writer = saveWriter("it_" + key + "_writer");
        Member user = saveUser("it_" + key + "_user");
        Category category = saveCategory("통합" + key, "it-" + key);
        String writerToken = login(writer);
        String userToken = login(user);
        long postId = createPost(writerToken, category.getId(), "댓글 시나리오 글");
        return new Fixture(writerToken, userToken, category.getId(), postId);
    }

    private long createPost(String token, Long categoryId, String title) throws Exception {
        var result = postJson("/api/posts", token, """
                { "categoryId": %d, "title": "%s", "content": "본문", "status": "PUBLISHED" }
                """.formatted(categoryId, title))
                .andExpect(status().isCreated());
        Number id = read(result, "$.data.id");
        return id.longValue();
    }

    private long createComment(String token, long postId, String content, Long parentId) throws Exception {
        String parent = parentId == null ? "null" : String.valueOf(parentId);
        var result = postJson("/api/posts/" + postId + "/comments", token, """
                { "content": "%s", "parentId": %s }
                """.formatted(content, parent))
                .andExpect(status().isCreated());
        Number id = read(result, "$.data.commentId");
        return id.longValue();
    }

    private record Fixture(String writerToken, String userToken, Long categoryId, long postId) {
    }
}
