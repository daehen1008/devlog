package com.ptech.devlog.admin.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.mapping.JpaMetamodelMappingContext;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ptech.devlog.category.dto.CategoryDto;
import com.ptech.devlog.category.service.CategoryService;
import com.ptech.devlog.global.config.SecurityConfig;
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.global.security.JwtAccessDeniedHandler;
import com.ptech.devlog.global.security.JwtAuthenticationEntryPoint;
import com.ptech.devlog.global.security.JwtProvider;
import com.ptech.devlog.member.repository.MemberRepository;

/**
 * AdminCategoryController 슬라이스 테스트 - 관리자 카테고리 관리 (API-406 ~ 408, 415)
 * - 권한, 요청 검증, 응답 상태 코드만 확인 (서비스 로직은 CategoryServiceTest)
 */
@WebMvcTest(AdminCategoryController.class)
@Import({
        SecurityConfig.class,
        JwtAuthenticationEntryPoint.class,
        JwtAccessDeniedHandler.class
})
@MockitoBean(types = {
        JwtProvider.class,
        MemberRepository.class,
        JpaMetamodelMappingContext.class
})
class AdminCategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoryService categoryService;

    @Test
    @DisplayName("[API-415] 관리자는 카테고리 전체 목록을 볼 수 있다")
    void getCategories_byAdmin_ok() throws Exception {
        given(categoryService.getAdminCategories()).willReturn(List.of(
                new CategoryDto.AdminCategoryItem(1L, "백엔드", "backend", 1, "Y", 3L)));

        mockMvc.perform(get("/api/admin/categories").with(authentication(login("ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].slug").value("backend"))
                .andExpect(jsonPath("$.data[0].postCount").value(3));
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"ROLE_USER", "ROLE_WRITER"})
    @DisplayName("[API-415] 관리자가 아니면 403 FORBIDDEN")
    void getCategories_notAdmin_forbidden(String role) throws Exception {
        mockMvc.perform(get("/api/admin/categories").with(authentication(login(role))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        verifyNoInteractions(categoryService);
    }

    @Test
    @DisplayName("[API-406] 등록하면 201 CREATED와 카테고리 번호를 돌려준다")
    void createCategory_created() throws Exception {
        given(categoryService.createCategory(new CategoryDto.CreateRequest("데이터", "data", null)))
                .willReturn(new CategoryDto.CategoryResponse(9L, "데이터", "data"));

        mockMvc.perform(post("/api/admin/categories")
                        .with(authentication(login("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "데이터", "slug": "data" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.categoryId").value(9));
    }

    @ParameterizedTest(name = "slug \"{0}\"")
    @ValueSource(strings = {"Backend", "a", "백엔드", "back_end"})
    @DisplayName("[API-406] slug가 영문 소문자·숫자·- 2~30자가 아니면 400 INVALID_INPUT")
    void createCategory_invalidSlug_badRequest(String slug) throws Exception {
        mockMvc.perform(post("/api/admin/categories")
                        .with(authentication(login("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "테스트", "slug": "%s" }
                                """.formatted(slug)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        verifyNoInteractions(categoryService);
    }

    @Test
    @DisplayName("[API-407] 사용 여부(useYn)가 Y·N이 아니면 400 INVALID_INPUT")
    void updateCategory_invalidUseYn_badRequest() throws Exception {
        mockMvc.perform(put("/api/admin/categories/{categoryId}", 1L)
                        .with(authentication(login("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "백엔드", "slug": "backend", "useYn": "X" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        verifyNoInteractions(categoryService);
    }

    @Test
    @DisplayName("[API-407] 이름이 겹치면 409 DUPLICATE_CATEGORY_NAME")
    void updateCategory_duplicateName_conflict() throws Exception {
        given(categoryService.updateCategory(any(), any()))
                .willThrow(new BusinessException(ErrorCode.DUPLICATE_CATEGORY_NAME));

        mockMvc.perform(put("/api/admin/categories/{categoryId}", 1L)
                        .with(authentication(login("ROLE_ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "name": "프론트엔드", "slug": "backend", "useYn": "Y" }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_CATEGORY_NAME"));
    }

    @Test
    @DisplayName("[API-408] 글이 있는 카테고리를 삭제하면 409 CATEGORY_IN_USE")
    void deleteCategory_inUse_conflict() throws Exception {
        willThrow(new BusinessException(ErrorCode.CATEGORY_IN_USE))
                .given(categoryService).deleteCategory(1L);

        mockMvc.perform(delete("/api/admin/categories/{categoryId}", 1L)
                        .with(authentication(login("ROLE_ADMIN"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CATEGORY_IN_USE"));
    }

    @Test
    @DisplayName("[API-408] 로그인하지 않으면 401 UNAUTHORIZED")
    void deleteCategory_withoutLogin_unauthorized() throws Exception {
        mockMvc.perform(delete("/api/admin/categories/{categoryId}", 1L))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(categoryService);
    }

    private UsernamePasswordAuthenticationToken login(String role) {
        return UsernamePasswordAuthenticationToken.authenticated(
                1L, null, AuthorityUtils.createAuthorityList(role));
    }
}
