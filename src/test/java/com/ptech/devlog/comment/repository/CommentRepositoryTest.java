package com.ptech.devlog.comment.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;

import com.ptech.devlog.comment.entity.Comment;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.post.entity.Post;

import jakarta.persistence.EntityManager;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)

class CommentRepositoryTest {

	@Autowired
	private CommentRepository commentRepository;
	
	@Autowired
	private EntityManager em;
	
    private Member writer;
    private Post post;

    @BeforeEach
    void setUp() {

    	this.writer = Member.builder()
    	        .email("comment-test@example.com")
    	        .password("encoded-password")
    	        .username("CommentTestUser")
    	        .nickname("테스트작성자")
    	        .build();
        em.persist(writer);

        this.post = Post.builder()
                .writer(writer)
                .title("댓글 테스트 게시글")
                .content("테스트용 게시글입니다.")
                .build();
        em.persist(post);

        em.flush();
    }
    
    @Test
    @DisplayName("[API-202] 삭제된 댓글은 대댓글의 부모로 조회되지 않는다")
    void findByIdAndDeletedYn_deletedParent_returnsEmpty() {

    	// given
    	Comment parent = new Comment(post, writer, null, "부모 댓글");
    	em.persist(parent);
    	parent.softDelete();
    	em.flush();
    	em.clear();

        // when
    	Optional<Comment> result = commentRepository.findByIdAndDeletedYn(parent.getId(), "N");

        // then
    	assertThat(result).isEmpty();
    }
}
