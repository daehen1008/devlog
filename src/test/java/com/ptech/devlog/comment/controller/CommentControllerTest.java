package com.ptech.devlog.comment.controller;

import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

import com.ptech.devlog.comment.dto.CommentDto;
import com.ptech.devlog.comment.service.CommentService;
import com.ptech.devlog.global.config.SecurityConfig;
import com.ptech.devlog.global.security.JwtAccessDeniedHandler;
import com.ptech.devlog.global.security.JwtAuthenticationEntryPoint;
import com.ptech.devlog.global.security.JwtProvider;
import com.ptech.devlog.member.repository.MemberRepository;

@WebMvcTest(CommentController.class)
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
class CommentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CommentService commentService;

    @Test
    @DisplayName("[API-202] 로그인하지 않으면 401 UNAUTHORIZED")
    void createComment_withoutLogin_returnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/posts/{postId}/comments", 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "content": "댓글 작성 테스트",
                            "parentId": null
                        }
                        """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        verifyNoInteractions(commentService);
    }

    @Test
    @DisplayName("[API-202] 작성에 성공하면 201 CREATED로 응답한다")
    void createComment_success_returnsCreated() throws Exception {
        // given
        var login = UsernamePasswordAuthenticationToken.authenticated(
                31L, null, AuthorityUtils.createAuthorityList("ROLE_USER"));

        var request = new CommentDto.CreateRequest("댓글 작성 테스트", null);

        given(commentService.createComment(31L, 1L, request))
                .willReturn(new CommentDto.CreateResponse(5L));

        // when & then
        mockMvc.perform(post("/api/posts/{postId}/comments", 1L)
                .with(authentication(login))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "content": "댓글 작성 테스트",
                            "parentId": null
                        }
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.code").value("SUCCESS"))
                .andExpect(jsonPath("$.data.commentId").value(5));
    }

    @ParameterizedTest(name = "댓글 {0}자")
    @ValueSource(ints = {0, 1001})
    @DisplayName("[API-202] 내용이 비어 있거나 1,000자를 넘으면 400 INVALID_INPUT")
    void createComment_invalidContent_returnsBadRequest(int length) throws Exception {
        // given
        var login = UsernamePasswordAuthenticationToken.authenticated(
                31L, null, AuthorityUtils.createAuthorityList("ROLE_USER"));

        String content = "가".repeat(length);

        // when & then
        mockMvc.perform(post("/api/posts/{postId}/comments", 1L)
                .with(authentication(login))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"content": "%s", "parentId": null}
                        """.formatted(content)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.data[0].field").value("content"));

        verifyNoInteractions(commentService);
    }

    @Test
    @DisplayName("[API-203] 로그인하지 않으면 401 UNAUTHORIZED")
    void updateComment_withoutLogin_returnsUnauthorized() throws Exception {
        mockMvc.perform(patch("/api/comments/{commentId}", 6L)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "content": "댓글 수정 테스트"
                        }
                        """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        verifyNoInteractions(commentService);
    }

    @ParameterizedTest(name = "댓글 수정 {0}자")
    @ValueSource(ints = {0, 1001})
    @DisplayName("[API-203] 내용이 비어 있거나 1,000자를 넘으면 400 INVALID_INPUT")
    void updateComment_invalidContent_returnsBadRequest(int length) throws Exception {
        // given
        var login = UsernamePasswordAuthenticationToken.authenticated(
                31L, null, AuthorityUtils.createAuthorityList("ROLE_USER"));

        String content = "가".repeat(length);

        // when & then
        mockMvc.perform(patch("/api/comments/{commentId}", 6L)
                .with(authentication(login))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"content": "%s"}
                        """.formatted(content)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("INVALID_INPUT"))
                .andExpect(jsonPath("$.data[0].field").value("content"));

        verifyNoInteractions(commentService);
    }

    @Test
    @DisplayName("[API-204] 로그인하지 않으면 401 UNAUTHORIZED")
    void deleteComment_withoutLogin_returnsUnauthorized() throws Exception {
        mockMvc.perform(delete("/api/comments/{commentId}", 6L))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        verifyNoInteractions(commentService);
    }
}
