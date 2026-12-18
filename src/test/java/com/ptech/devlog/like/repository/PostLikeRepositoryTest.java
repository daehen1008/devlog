package com.ptech.devlog.like.repository;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;

import com.ptech.devlog.like.entity.PostLike;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.post.entity.Post;

import jakarta.persistence.EntityManager;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class PostLikeRepositoryTest {
    @Autowired
    private PostLikeRepository postLikeRepository;

    @Autowired
    private EntityManager em;

    private Member writer;
    private Post post;

    @BeforeEach
    void setUp() {
        this.writer = Member.builder()
                .email("post-like-test@example.com")
                .password("encoded-password")
                .username("postLikeTestUser")
                .nickname("테스트작성자")
                .build();
        em.persist(writer);

        this.post = Post.builder()
                        .writer(writer)
                        .title("좋아요 테스트 게시글")
                        .content("테스트용 게시글입니다.")
                        .build();
        em.persist(post);

        em.flush();
    }

    @Test
    @DisplayName("[API-107] 같은 회원이 같은 글에 좋아요를 두 번 저장하면 UNIQUE 제약 위반 예외가 발생한다")
    void save_duplicateLike_throwsException() {
        // given
        PostLike firstLike = PostLike.builder()
                .post(post)
                .member(writer)
                .build();

        postLikeRepository.saveAndFlush(firstLike);

        // when & then
        PostLike secondLike = PostLike.builder()
                .post(post)
                .member(writer)
                .build();

        assertThatThrownBy(() -> postLikeRepository.saveAndFlush(secondLike))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
