package com.ptech.devlog.post.Repository;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.post.entity.Post;

import jakarta.persistence.EntityManager;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class PostRepositoryTest {
    @Autowired
    private PostRepository postRepository;

    @Autowired
    private EntityManager em;

    private Long postId;

    @BeforeEach
    void setUp() {
        Member writer = Member.builder().email("post-like-test@example.com")
                                        .password("encoded-password")
                                        .username("postLikeTestUser")
                                        .nickname("테스트작성자")
                                        .build();
        em.persist(writer);

        Post post = Post.builder()
                        .writer(writer)
                        .title("좋아요 테스트 게시글")
                        .content("테스트용 게시글입니다.")
                        .build();
        em.persist(post);

        em.flush();

        postId = post.getId();

        em.clear();
    }

    @Test
    @DisplayName("[API-107] like_cnt 증가 쿼리는 1씩 올린다")
    void increaseLikeCount_success_increasesByOne() {
        // given
        int beforeCount = postRepository.findLikeCountById(postId);

        // when
        int updatedRows = postRepository.increaseLikeCount(postId);

        // then
        int afterCount = postRepository.findLikeCountById(postId);

        assertThat(updatedRows).isEqualTo(1);
        assertThat(afterCount).isEqualTo(beforeCount + 1);
    }

    @Test
    @DisplayName("[API-108] like_cnt 감소 쿼리는 0 아래로 내려가지 않는다")
    void decreaseLikeCount_neverGoesBelowZero() {
        // given
        postRepository.increaseLikeCount(postId);

        // when
        int firstRows = postRepository.decreaseLikeCount(postId);
        int firstCount = postRepository.findLikeCountById(postId);

        int secondRows = postRepository.decreaseLikeCount(postId);
        int secondCount = postRepository.findLikeCountById(postId);

        // then
        assertThat(firstRows).isEqualTo(1);
        assertThat(firstCount).isEqualTo(0);

        assertThat(secondRows).isEqualTo(0);
        assertThat(secondCount).isEqualTo(0);
    }
}
