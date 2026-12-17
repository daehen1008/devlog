package com.ptech.devlog.bookmark.repository;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import com.ptech.devlog.bookmark.entity.Bookmark;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.post.entity.Post;

import jakarta.persistence.EntityManager;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class BookmarkRepositoryTest {
    @Autowired
    private BookmarkRepository bookmarkRepository;

    @Autowired
    private EntityManager em;

    private Member writer;
    private Post post;

    @BeforeEach
    void setUp() {
        this.writer = Member.builder()
                .email("bookmark-test@example.com")
                .password("encoded-password")
                .username("BookmarkTestUser")
                .nickname("테스트작성자")
                .build();
        em.persist(writer);

        this.post = Post.builder()
                .writer(writer)
                .title("북마크 테스트 게시글")
                .content("테스트용 게시글입니다.")
                .build();
        em.persist(post);

        em.flush();
    }

    @Test
    @DisplayName("[API-109] 같은 회원이 같은 글을 두 번 북마크로 저장하면 UNIQUE 제약 위반 예외가 발생한다.")
    void save_duplicateBookmark_throwsException() {
        // given
        Bookmark firstBookmark = Bookmark.builder()
                .post(post)
                .member(writer)
                .build();

        bookmarkRepository.saveAndFlush(firstBookmark);

        // when & then
        Bookmark secondBookmark = Bookmark.builder()
                .post(post)
                .member(writer)
                .build();

        assertThatThrownBy(() -> bookmarkRepository.saveAndFlush(secondBookmark))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
