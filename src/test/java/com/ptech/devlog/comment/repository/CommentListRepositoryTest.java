package com.ptech.devlog.comment.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import com.ptech.devlog.comment.entity.Comment;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.post.entity.Post;

import jakarta.persistence.EntityManager;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CommentListRepositoryTest {

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private EntityManager em;

    private Member writer;
    private Post post;

    @BeforeEach
    void setUp() {

        this.writer = Member.builder()
                .email("comment-list-test@example.com")
                .password("encoded-password")
                .username("CommentListUser")
                .nickname("테스트작성자")
                .build();
        em.persist(writer);
        

        this.post = Post.builder()
                .writer(writer)
                .title("댓글 목록 테스트 게시글")
                .content("테스트용 게시글입니다.")
                .build();

        em.persist(post);

        em.flush();
    }
    
    @Test
    @DisplayName("[API-201] 일반 댓글만 조회하고 대댓글은 제외한다")
    void findRootCommentsByPostId_returnsOnlyRootComments() {

        // given
    	Comment parent = new Comment(post, writer, null, "일반 댓글");
    	em.persist(parent);
    	
    	Comment reply = new Comment(post, writer, parent, "대댓글");
    	em.persist(reply);
    	
    	em.flush();
    	em.clear();
        // when
    	Page<Comment> result = commentRepository.findRootCommentsByPostId(
    			post.getId(),
    			PageRequest.of(0, 20)
    			);
        // then
    	assertThat(result.getContent()).hasSize(1);
    	assertThat(result.getContent().get(0).getId()).isEqualTo(parent.getId());
    }
    
    @Test
    @DisplayName("[API-201] 삭제된 부모 댓글에 대댓글이 남아 있으면 조회된다")
    void findRootCommentsByPostId_deletedParentWithReply_returnsParent() {
    	
        // given
    	Comment parent = new Comment(post, writer, null, "일반 댓글");
    	em.persist(parent);
    	
    	Comment reply = new Comment(post, writer, parent, "대댓글");
    	em.persist(reply);
    	parent.softDelete();

    	em.flush();
    	em.clear();
        // when
    	Page<Comment> result = commentRepository.findRootCommentsByPostId(
    			post.getId(),
    			PageRequest.of(0, 20)
    			);
        // then
    	assertThat(result.getContent()).hasSize(1);
    	assertThat(result.getContent().get(0).getId()).isEqualTo(parent.getId());
    	assertThat(result.getContent().get(0).isDeleted()).isTrue();
    }
    
    @Test
    @DisplayName("[API-201] 대댓글이 없는 삭제된 댓글은 조회되지 않는다")
    void findRootCommentsByPostId_deletedParentWithoutReply_returnsEmpty() {
    	
        // given
    	Comment parent = new Comment(post, writer, null, "일반 댓글");
    	em.persist(parent);
    	
    	parent.softDelete();

    	em.flush();
    	em.clear();
    	
        // when
    	Page<Comment> result = commentRepository.findRootCommentsByPostId(
    			post.getId(),
    			PageRequest.of(0, 20)
    			);
        // then
    	assertThat(result.getContent()).isEmpty();
    }
    
    @Test
    @DisplayName("[API-201] 부모 댓글과 대댓글이 모두 삭제되면 조회되지 않는다")
    void findRootCommentsByPostId_allDeleted_returnsEmpty() {
    	
        // given
    	Comment parent = new Comment(post, writer, null, "일반 댓글");
    	em.persist(parent);
    	
    	Comment reply = new Comment(post, writer, parent, "대댓글");
    	em.persist(reply);
    	
    	parent.softDelete();
    	reply.softDelete();

    	em.flush();
    	em.clear();
        // when
    	Page<Comment> result = commentRepository.findRootCommentsByPostId(
    			post.getId(),
    			PageRequest.of(0, 20)
    			);
        // then
    	assertThat(result.getContent()).isEmpty();
    }
    
    @Test
    @DisplayName("[API-201] 해당 게시글의 일반 댓글만 조회한다")
    void findRootCommentsByPostId_returnsOnlyTargetPostComments() {

        // given
    	Post otherPost = Post.builder()
    	        .writer(writer)
    	        .title("다른 게시글")
    	        .content("다른 게시글의 내용입니다.")
    	        .build();

    	em.persist(otherPost);

    	Comment parentA = new Comment(post, writer, null, "댓글 A");
    	em.persist(parentA);

    	Comment parentB = new Comment(otherPost, writer, null, "댓글 B");
    	em.persist(parentB);
    	
    	em.flush();
    	em.clear();
    	
        // when
    	Page<Comment> result = commentRepository.findRootCommentsByPostId(
    			post.getId(),
    			PageRequest.of(0, 20)
    			);
        // then
    	assertThat(result.getContent()).hasSize(1);
    	assertThat(result.getContent().get(0).getId()).isEqualTo(parentA.getId());
    }

    @Test
    @DisplayName("[API-201] 지정한 부모 댓글의 대댓글만 조회한다")
    void findRepliesByParentIds_returnsOnlyTargetReplies() {

        // given
    	Post otherPost = Post.builder()
    	        .writer(writer)
    	        .title("다른 게시글")
    	        .content("다른 게시글의 내용입니다.")
    	        .build();

    	em.persist(otherPost);

    	Comment parentA = new Comment(post, writer, null, "댓글 A");
    	em.persist(parentA);

    	Comment parentB = new Comment(otherPost, writer, null, "댓글 B");
    	em.persist(parentB);
    	
    	Comment replyA = new Comment(post, writer, parentA, "대댓글 A");
    	em.persist(replyA);

    	Comment replyB = new Comment(otherPost, writer, parentB, "대댓글 B");
    	em.persist(replyB);
    	
    	em.flush();
    	em.clear();
        // when
    	List<Comment> result = commentRepository.findRepliesByParentIds(List.of(parentA.getId()));
        // then
    	assertThat(result).hasSize(1);
    	assertThat(result.get(0).getId()).isEqualTo(replyA.getId());
    	
    }
}