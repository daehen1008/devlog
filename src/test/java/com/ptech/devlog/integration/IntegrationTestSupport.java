package com.ptech.devlog.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;
import com.ptech.devlog.category.entity.Category;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberRole;

import jakarta.persistence.EntityManager;

/**
 * 통합 테스트 공통 부모 클래스 (시나리오 테스트는 이 클래스를 상속해서 작성)
 *
 * - @SpringBootTest       : 서버 전체(컨트롤러·서비스·Repository·Security)를 실제로 띄움, Mock 사용 안 함
 * - @AutoConfigureMockMvc : 포트를 열지 않고 HTTP 요청을 보낼 수 있게 해 줌
 * - @ActiveProfiles       : application-test.yaml 사용 → devlog_test DB에 연결
 * - @Transactional        : 테스트마다 끝나면 자동 롤백 → DB에 데이터가 남지 않음
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
public abstract class IntegrationTestSupport {

    /** 테스트 회원의 공통 비밀번호 (회원가입 규칙: 8~20자, 영문·숫자·특수문자) */
    protected static final String PASSWORD = "Test1234!";

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected EntityManager em;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    // ===================================================
    // 1. 테스트 데이터 준비
    // ===================================================

    /** 일반 회원(USER) 저장 */
    protected Member saveUser(String username) {
        Member member = newMember(username);
        em.persist(member);
        return member;
    }

    /** 작성자(WRITER) 저장 - 신청 → 승인까지 끝난 회원 */
    protected Member saveWriter(String username) {
        Member member = newMember(username);
        member.applyWriter("작가 신청");
        member.approveWriter();
        em.persist(member);
        return member;
    }

    /** 관리자(ADMIN) 저장 - 관리자로 바꾸는 API가 없어서 역할을 직접 넣음 */
    protected Member saveAdmin(String username) {
        Member member = newMember(username);
        ReflectionTestUtils.setField(member, "role", MemberRole.ADMIN);
        em.persist(member);
        return member;
    }

    /** 카테고리 저장 (글 발행에 필요) */
    protected Category saveCategory(String name, String slug) {
        Category category = Category.builder().name(name).slug(slug).build();
        em.persist(category);
        return category;
    }

    private Member newMember(String username) {
        return Member.builder()
                .email(username + "@it.test")
                .password(passwordEncoder.encode(PASSWORD))   // 실제 로그인을 하므로 암호화해서 저장
                .username(username)
                .nickname(username)
                .build();
    }

    // ===================================================
    // 2. 로그인
    // ===================================================

    /** 로그인 API를 실제로 호출해서 액세스 토큰을 꺼내 옴 */
    protected String login(Member member) throws Exception {
        return login(member.getEmail(), PASSWORD);
    }

    /** 회원가입 API로 만든 회원처럼 이메일·비밀번호만 알 때 사용 */
    protected String login(String email, String password) throws Exception {
        ResultActions result = postJson("/api/auth/login", null, """
                { "email": "%s", "password": "%s" }
                """.formatted(email, password))
                .andExpect(status().isOk());
        return read(result, "$.data.accessToken");
    }

    // ===================================================
    // 3. API 호출 (token이 null이면 비로그인, body는 JSON 문자열)
    // ===================================================

    protected ResultActions getJson(String url, String token) throws Exception {
        return send(get(url), token, null);
    }

    protected ResultActions postJson(String url, String token, String body) throws Exception {
        return send(post(url), token, body);
    }

    protected ResultActions putJson(String url, String token, String body) throws Exception {
        return send(put(url), token, body);
    }

    protected ResultActions patchJson(String url, String token, String body) throws Exception {
        return send(patch(url), token, body);
    }

    protected ResultActions deleteJson(String url, String token, String body) throws Exception {
        return send(delete(url), token, body);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String token, String body) throws Exception {
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(body);
        }

        flushAndClear();      // 준비한 데이터를 DB에 반영하고 요청
        ResultActions result = mockMvc.perform(request);
        flushAndClear();      // 요청 결과를 DB에 반영 → 다음 요청은 DB에서 새로 읽음
        return result;
    }

    /**
     * 테스트 전체가 트랜잭션 하나라서, 요청이 여러 번이어도 1차 캐시를 같이 쓴다.
     * 비우지 않으면 좋아요 수·조회수처럼 UPDATE 쿼리로 바뀐 값이 예전 값으로 보일 수 있다.
     */
    private void flushAndClear() {
        em.flush();
        em.clear();
    }

    // ===================================================
    // 4. 응답에서 값 꺼내기
    // ===================================================

    /** 응답 JSON에서 값 하나를 꺼냄 (예: read(result, "$.data.id")) */
    protected <T> T read(ResultActions result, String path) throws Exception {
        String json = result.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        return JsonPath.read(json, path);
    }
}
