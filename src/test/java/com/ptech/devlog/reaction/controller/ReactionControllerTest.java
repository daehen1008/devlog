package com.ptech.devlog.reaction.controller;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.mapping.JpaMetamodelMappingContext;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.ptech.devlog.global.config.SecurityConfig;
import com.ptech.devlog.global.security.JwtAccessDeniedHandler;
import com.ptech.devlog.global.security.JwtAuthenticationEntryPoint;
import com.ptech.devlog.global.security.JwtProvider;
import com.ptech.devlog.member.repository.MemberRepository;
import com.ptech.devlog.reaction.service.ReactionService;

@WebMvcTest(ReactionController.class)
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

class ReactionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReactionService reactionService;

    @ParameterizedTest(name = "{0} /api/posts/1/likes")
    @ValueSource(strings = {"POST", "DELETE"})
    @DisplayName("[API-107·108] 로그인하지 않으면 401 UNAUTHORIZED")
    void likes_withoutLogin_returnsUnauthorized(String method) throws Exception {

        mockMvc.perform(request(HttpMethod.valueOf(method),
                "/api/posts/{postId}/likes", 1L))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        verifyNoInteractions(reactionService);
    }

    @ParameterizedTest(name = "{0} /api/posts/1/bookmarks")
    @ValueSource(strings = {"POST", "DELETE"})
    @DisplayName("[API-109·110] 로그인하지 않으면 401 UNAUTHORIZED")
    void bookmarks_withoutLogin_returnsUnauthorized(String method) throws Exception {
        mockMvc.perform(request(HttpMethod.valueOf(method),
                "/api/posts/{postId}/bookmarks", 1L))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));

        verifyNoInteractions(reactionService);
    }
}
