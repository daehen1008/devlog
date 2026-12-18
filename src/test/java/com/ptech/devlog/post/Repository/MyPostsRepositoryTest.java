
package com.ptech.devlog.post.Repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDateTime;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.util.ReflectionTestUtils;

import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.repository.MemberRepository;
import com.ptech.devlog.post.entity.Post;
import com.ptech.devlog.post.entity.PostStatus;

import jakarta.persistence.EntityManager;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:mysql://localhost:3306/devlog_test",
        "spring.jpa.hibernate.ddl-auto=none",
        "spring.sql.init.mode=never",
        "spring.flyway.enabled=false",
        "spring.liquibase.enabled=false"
})
class MyPostsRepositoryTest {

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private EntityManager entityManager;

    // 테스트용 작성자 생성
    private Member createWriter(String nickname) {

        String uniqueId = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 12);

        Member member = Member.builder()
                .email("test_" + uniqueId + "@devlog.com")
                .password("encodedPassword")
                .username("test_" + uniqueId)
                .nickname(nickname)
                .build();

        member.applyWriter("Repository 테스트용 신청");
        member.approveWriter();

        return memberRepository.saveAndFlush(member);
    }

    // 테스트용 게시글 생성
    private Post createPost(
            Member writer,
            String title,
            PostStatus status,
            boolean hidden,
            LocalDateTime createdAt) {

        Post post = Post.builder()
                .writer(writer)
                .title(title)
                .content("Repository 테스트 게시글입니다.")
                .summary("테스트 게시글 요약입니다.")
                .status(PostStatus.DRAFT)
                .build();

        // 조회 테스트에 필요한 상태 설정
        ReflectionTestUtils.setField(
                post, "status", status);

        if (status == PostStatus.PUBLISHED) {

            ReflectionTestUtils.setField(
                    post, "publishedAt", createdAt);
        }

        if (hidden) {
            post.hide();
        }

        Post savedPost =
                postRepository.saveAndFlush(post);

        // JPA Auditing의 생성일 자동 설정 이후
        // 테스트에 필요한 생성일을 지정
        entityManager.createNativeQuery("""
                UPDATE post
                SET created_at = :createdAt
                WHERE post_id = :postId
                """)
                .setParameter("createdAt", createdAt)
                .setParameter("postId", savedPost.getId())
                .executeUpdate();

        return savedPost;
    }

    @Test
    @DisplayName("[API-016] 작성자 + 상태 조건으로 삭제 글을 빼고 최신순 페이징 조회한다")
    void findMyPosts_filterAndPaging() {

        // 0. 테스트 전용 DB 연결 확인
        String databaseName = (String) entityManager
                .createNativeQuery("SELECT DATABASE()")
                .getSingleResult();

        assertThat(databaseName)
                .isEqualTo("devlog_test");

        // given
        Member writer = createWriter("본인작성자");
        Member otherWriter = createWriter("다른작성자");

        LocalDateTime baseTime =
                LocalDateTime.of(2026, 12, 15, 10, 0);

        Post published = createPost(
                writer,
                "API-016 공개 게시글",
                PostStatus.PUBLISHED,
                false,
                baseTime.minusDays(2));

        Post draft = createPost(
                writer,
                "API-016 임시저장 게시글",
                PostStatus.DRAFT,
                false,
                baseTime.minusDays(1));

        Post hidden = createPost(
                writer,
                "API-016 숨김 게시글",
                PostStatus.PUBLISHED,
                true,
                baseTime);

        Post otherPost = createPost(
                otherWriter,
                "API-016 다른 작성자 게시글",
                PostStatus.PUBLISHED,
                false,
                baseTime.plusDays(1));

        Long writerId = writer.getId();

        Long publishedId = published.getId();
        Long draftId = draft.getId();
        Long hiddenId = hidden.getId();
        Long otherPostId = otherPost.getId();

        // 영속성 컨텍스트 초기화
        entityManager.flush();
        entityManager.clear();

        Sort sort = Sort.by(
                Sort.Direction.DESC,
                "createdAt",
                "id");

        // when 1. 전체 게시글 조회
        Page<Post> allPosts =
                postRepository.findMyPosts(
                        writerId,
                        PostStatus.DELETED,
                        null,
                        PageRequest.of(0, 10, sort));

        // then 1. 본인 게시글만 최신순 조회
        assertThat(allPosts.getTotalElements())
                .isEqualTo(3);

        assertThat(allPosts.getContent())
                .extracting(Post::getId)
                .containsExactly(
                        hiddenId,
                        draftId,
                        publishedId)
                .doesNotContain(otherPostId);

        assertThat(allPosts.getContent())
                .allSatisfy(post ->
                        assertThat(post.getWriter().getId())
                                .isEqualTo(writerId));

        // 숨김 게시글 포함 확인
        assertThat(allPosts.getContent().get(0).isHidden())
                .isTrue();

        // 임시저장 게시글 포함 확인
        assertThat(allPosts.getContent().get(1).getStatus())
                .isEqualTo(PostStatus.DRAFT);

        // when 2. 발행 게시글 필터링
        Page<Post> publishedPosts =
                postRepository.findMyPosts(
                        writerId,
                        PostStatus.DELETED,
                        PostStatus.PUBLISHED,
                        PageRequest.of(0, 10, sort));

        // then 2. 발행 및 숨김 게시글 조회
        assertThat(publishedPosts.getTotalElements())
                .isEqualTo(2);

        assertThat(publishedPosts.getContent())
                .extracting(Post::getId)
                .containsExactly(
                        hiddenId,
                        publishedId);

        // when 3. 임시저장 게시글 필터링
        Page<Post> draftPosts =
                postRepository.findMyPosts(
                        writerId,
                        PostStatus.DELETED,
                        PostStatus.DRAFT,
                        PageRequest.of(0, 10, sort));

        // then 3. 임시저장 게시글만 조회
        assertThat(draftPosts.getTotalElements())
                .isEqualTo(1);

        assertThat(draftPosts.getContent())
                .extracting(Post::getId)
                .containsExactly(draftId);

        // when 4. 첫 번째 페이지 조회
        Page<Post> firstPage =
                postRepository.findMyPosts(
                        writerId,
                        PostStatus.DELETED,
                        null,
                        PageRequest.of(0, 2, sort));

        // then 4. 최신 게시글 2개 조회
        assertThat(firstPage.getContent())
                .extracting(Post::getId)
                .containsExactly(
                        hiddenId,
                        draftId);

        assertThat(firstPage.getTotalElements())
                .isEqualTo(3);

        assertThat(firstPage.getTotalPages())
                .isEqualTo(2);

        assertThat(firstPage.hasNext())
                .isTrue();

        // when 5. 두 번째 페이지 조회
        Page<Post> secondPage =
                postRepository.findMyPosts(
                        writerId,
                        PostStatus.DELETED,
                        null,
                        PageRequest.of(1, 2, sort));

        // then 5. 나머지 게시글 1개 조회
        assertThat(secondPage.getContent())
                .extracting(Post::getId)
                .containsExactly(publishedId);

        assertThat(secondPage.getTotalElements())
                .isEqualTo(3);

        assertThat(secondPage.getTotalPages())
                .isEqualTo(2);

        assertThat(secondPage.hasNext())
                .isFalse();
    }
}
