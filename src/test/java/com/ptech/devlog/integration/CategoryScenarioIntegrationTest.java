package com.ptech.devlog.integration;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ptech.devlog.category.entity.Category;
import com.ptech.devlog.member.entity.Member;

/**
 * 통합 테스트 - 카테고리 시나리오 (13, 14)
 */
class CategoryScenarioIntegrationTest extends IntegrationTestSupport {

    @Test
    @DisplayName("[시나리오 13] 관리자가 카테고리를 사용 중지하면 그 카테고리로 발행할 수 없고 카테고리 목록에서도 빠진다")
    void disableCategory_cannotPublish_andHiddenFromList() throws Exception {
        Member admin = saveAdmin("it_s13_admin");
        Member writer = saveWriter("it_s13_writer");
        Category category = saveCategory("통합시나리오13", "it-s13");
        String adminToken = login(admin);
        String writerToken = login(writer);

        // ===== 1. 사용 중지 전에는 카테고리 목록에 있다 =====
        getJson("/api/categories", null)
                .andExpect(jsonPath("$.data[?(@.slug == 'it-s13')]").isNotEmpty());

        // ===== 2. 관리자가 사용 중지한다 =====
        putJson("/api/admin/categories/" + category.getId(), adminToken, """
                { "name": "통합시나리오13", "slug": "it-s13", "useYn": "N" }
                """)
                .andExpect(status().isOk());

        // ===== 3. 그 카테고리로 발행하면 400 =====
        postJson("/api/posts", writerToken, """
                { "categoryId": %d, "title": "중지된 카테고리 글", "content": "본문", "status": "PUBLISHED" }
                """.formatted(category.getId()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("CATEGORY_NOT_AVAILABLE"));

        // ===== 4. 일반 카테고리 목록에서 빠지고, 관리자 목록에는 useYn = N으로 남는다 =====
        getJson("/api/categories", null)
                .andExpect(jsonPath("$.data[?(@.slug == 'it-s13')]").isEmpty());
        getJson("/api/admin/categories", adminToken)
                .andExpect(jsonPath("$.data[?(@.slug == 'it-s13')].useYn").value("N"));
    }

    @Test
    @DisplayName("[시나리오 14] 글이 있는 카테고리를 삭제하면 409 CATEGORY_IN_USE이고 카테고리는 그대로 남는다")
    void deleteCategoryInUse_conflict() throws Exception {
        Member admin = saveAdmin("it_s14_admin");
        Member writer = saveWriter("it_s14_writer");
        Category category = saveCategory("통합시나리오14", "it-s14");
        String adminToken = login(admin);
        String writerToken = login(writer);

        postJson("/api/posts", writerToken, """
                { "categoryId": %d, "title": "카테고리 사용 글", "content": "본문", "status": "PUBLISHED" }
                """.formatted(category.getId()))
                .andExpect(status().isCreated());

        deleteJson("/api/admin/categories/" + category.getId(), adminToken, null)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CATEGORY_IN_USE"));

        getJson("/api/admin/categories", adminToken)
                .andExpect(jsonPath("$.data[?(@.slug == 'it-s14')].postCount").value(1));
    }

    @Test
    @DisplayName("[API-406·408] 관리자가 만든 카테고리는 글이 없으면 삭제되고 목록에서 사라진다")
    void createThenDeleteEmptyCategory_ok() throws Exception {
        Member admin = saveAdmin("it_cat_admin");
        String adminToken = login(admin);

        var created = postJson("/api/admin/categories", adminToken, """
                { "name": "통합새카테고리", "slug": "it-new-cat" }
                """)
                .andExpect(status().isCreated());
        Number categoryId = read(created, "$.data.categoryId");

        getJson("/api/categories", null)
                .andExpect(jsonPath("$.data[?(@.slug == 'it-new-cat')]").isNotEmpty());

        deleteJson("/api/admin/categories/" + categoryId, adminToken, null)
                .andExpect(status().isOk());

        getJson("/api/admin/categories", adminToken)
                .andExpect(jsonPath("$.data[?(@.slug == 'it-new-cat')]").isEmpty());
    }
}
