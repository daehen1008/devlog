package com.ptech.devlog.post.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.mapping.JpaMetamodelMappingContext;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ptech.devlog.global.config.SecurityConfig;
import com.ptech.devlog.global.response.PageResponse;
import com.ptech.devlog.global.security.JwtAccessDeniedHandler;
import com.ptech.devlog.global.security.JwtAuthenticationEntryPoint;
import com.ptech.devlog.global.security.JwtProvider;
import com.ptech.devlog.member.repository.MemberRepository;
import com.ptech.devlog.post.dto.PostDto;
import com.ptech.devlog.post.entity.PostStatus;
import com.ptech.devlog.post.service.PostService;

/**
 * PostController 슬라이스 테스트 (API-101 ~ 106)
 * - 권한(SecurityConfig), 요청 검증(@Valid), 응답 형식만 확인
 * - 서비스 로직은 PostServiceTest에서 확인
 */
@WebMvcTest(PostController.class)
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
class PostControllerTest {

    private static final Long WRITER_ID = 1L;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PostService postService;

    // ===================================================
    // 조회 (API-101, 102): 로그인 없이 가능
    // ===================================================

    @Test
    @DisplayName("[API-101] 로그인하지 않아도 피드를 볼 수 있고, 값을 안 보내면 최신순·1페이지·10개로 조회한다")
    void getFeed_withoutLogin_defaultParams() throws Exception {
        given(postService.getFeed("latest", "week", null, null, null, null, 1, 10))
                .willReturn(new PageResponse<>(List.of(), 1, 10, 0, 0, false));

        mockMvc.perform(get("/api/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.page").value(1));
    }

    @Test
    @DisplayName("[API-101] 페이지 번호에 숫자가 아닌 값을 보내면 400 INVALID_INPUT")
    void getFeed_invalidPage_badRequest() throws Exception {
        mockMvc.perform(get("/api/posts").param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        verifyNoInteractions(postService);
    }

    @Test
    @DisplayName("[API-102] 로그인하지 않아도 글 상세를 볼 수 있다")
    void getPost_withoutLogin_ok() throws Exception {
        mockMvc.perform(get("/api/posts/{postId}", 100L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    // ===================================================
    // 작성 (API-103): WRITER 이상
    // ===================================================

    @Test
    @DisplayName("[API-103] 로그인하지 않으면 401 UNAUTHORIZED")
    void createPost_withoutLogin_unauthorized() throws Exception {
        mockMvc.perform(post("/api/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        verifyNoInteractions(postService);
    }

    @Test
    @DisplayName("[API-103] 일반 회원(USER)이면 403 FORBIDDEN")
    void createPost_byUser_forbidden() throws Exception {
        mockMvc.perform(post("/api/posts")
                        .with(authentication(login("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        verifyNoInteractions(postService);
    }

    @Test
    @DisplayName("[API-103] 작성자(WRITER)가 작성하면 201 CREATED와 글 번호를 돌려준다")
    void createPost_byWriter_created() throws Exception {
        given(postService.createPost(eq(WRITER_ID), any(PostDto.CreateRequest.class)))
                .willReturn(new PostDto.CreateResponse(100L, PostStatus.DRAFT, null));

        mockMvc.perform(post("/api/posts")
                        .with(authentication(login("ROLE_WRITER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validCreateBody()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(100))
                .andExpect(jsonPath("$.data.status").value("DRAFT"));
    }

    @Test
    @DisplayName("[API-103] 제목이 비어 있으면 400 INVALID_INPUT")
    void createPost_blankTitle_badRequest() throws Exception {
        mockMvc.perform(post("/api/posts")
                        .with(authentication(login("ROLE_WRITER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "title": "", "content": "본문", "status": "DRAFT" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.data[0].field").value("title"));

        verifyNoInteractions(postService);
    }

    @Test
    @DisplayName("[API-103] 상태(status)를 안 보내면 400 INVALID_INPUT")
    void createPost_withoutStatus_badRequest() throws Exception {
        mockMvc.perform(post("/api/posts")
                        .with(authentication(login("ROLE_WRITER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "title": "제목", "content": "본문" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        verifyNoInteractions(postService);
    }

    @Test
    @DisplayName("[API-103] 태그가 10개를 넘으면 400 INVALID_INPUT")
    void createPost_tooManyTags_badRequest() throws Exception {
        mockMvc.perform(post("/api/posts")
                        .with(authentication(login("ROLE_WRITER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "title": "제목", "status": "DRAFT",
                                  "tags": ["t1","t2","t3","t4","t5","t6","t7","t8","t9","t10","t11"] }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        verifyNoInteractions(postService);
    }

    // ===================================================
    // 수정·상태 변경·삭제 (API-104 ~ 106): WRITER 이상
    // ===================================================

    @Test
    @DisplayName("[API-104] 작성자가 수정하면 200과 글 번호를 돌려준다")
    void updatePost_byWriter_ok() throws Exception {
        given(postService.updatePost(eq(WRITER_ID), eq(100L), any(PostDto.UpdateRequest.class)))
                .willReturn(new PostDto.IdResponse(100L));

        mockMvc.perform(put("/api/posts/{postId}", 100L)
                        .with(authentication(login("ROLE_WRITER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "title": "수정한 제목", "content": "본문" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(100));
    }

    @Test
    @DisplayName("[API-104] 일반 회원(USER)이면 403 FORBIDDEN")
    void updatePost_byUser_forbidden() throws Exception {
        mockMvc.perform(put("/api/posts/{postId}", 100L)
                        .with(authentication(login("ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "title": "수정한 제목" }
                                """))
                .andExpect(status().isForbidden());

        verifyNoInteractions(postService);
    }

    @Test
    @DisplayName("[API-105] 상태 값이 PostStatus에 없으면 400 INVALID_INPUT")
    void changeStatus_unknownStatus_badRequest() throws Exception {
        mockMvc.perform(patch("/api/posts/{postId}/status", 100L)
                        .with(authentication(login("ROLE_WRITER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "status": "OPEN" }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"));

        verifyNoInteractions(postService);
    }

    @Test
    @DisplayName("[API-106] 로그인하지 않으면 401 UNAUTHORIZED")
    void deletePost_withoutLogin_unauthorized() throws Exception {
        mockMvc.perform(delete("/api/posts/{postId}", 100L))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(postService);
    }

    @Test
    @DisplayName("[API-106] 작성자가 삭제하면 200 SUCCESS")
    void deletePost_byWriter_ok() throws Exception {
        mockMvc.perform(delete("/api/posts/{postId}", 100L)
                        .with(authentication(login("ROLE_WRITER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(postService).deletePost(WRITER_ID, 100L);
    }

    // ===================================================
    // 테스트 도우미
    // ===================================================

    private UsernamePasswordAuthenticationToken login(String role) {
        return UsernamePasswordAuthenticationToken.authenticated(
                WRITER_ID, null, AuthorityUtils.createAuthorityList(role));
    }

    private String validCreateBody() {
        return """
                { "title": "제목", "content": "본문", "status": "DRAFT", "tags": ["spring"] }
                """;
    }
}
