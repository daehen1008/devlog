package com.ptech.devlog.comment.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import com.ptech.devlog.comment.dto.CommentDto;
import com.ptech.devlog.comment.entity.Comment;
import com.ptech.devlog.comment.service.CommentService;
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.post.Repository.PostRepository;
import com.ptech.devlog.post.entity.Post;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(CommentService.class)
class CommentRepositoryTest {

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private EntityManager em;

    @Autowired
    private CommentService commentService;

    @Autowired
    private PostRepository postRepository;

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

    @Test
    @DisplayName("[API-203] 이미 삭제된 댓글이면 404 COMMENT_NOT_FOUND 예외가 발생한다")
    void updateComment_deletedComment_throwsException() {
        // given
        Comment comment = new Comment(post, writer, null, "수정 전 댓글");
        em.persist(comment);
        comment.softDelete();
        em.flush();
        em.clear();

        CommentDto.UpdateRequest request = new CommentDto.UpdateRequest("수정 후 댓글");

        // when & then
        assertThatThrownBy(() -> commentService.updateComment(writer.getId(), comment.getId(), request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.COMMENT_NOT_FOUND);
    }

    @Test
    @DisplayName("[API-204] 이미 삭제된 댓글을 다시 삭제하면 404 COMMENT_NOT_FOUND 예외가 발생한다")
    void deleteComment_deletedComment_throwsException() {
        // given
        Comment comment = new Comment(post, writer, null, "삭제 전 댓글");
        em.persist(comment);
        comment.softDelete();
        em.flush();
        em.clear();

        // when & then
        assertThatThrownBy(() -> commentService.deleteComment(writer.getId(), comment.getId()))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.COMMENT_NOT_FOUND);
    }

    @Test
    @DisplayName("[API-204] 댓글 수가 0이면 더 이상 감소하지 않는다")
    void decreaseCommentCount_whenZero_remainsZero() {
        // given
        assertThat(post.getCommentCnt()).isZero();

        // when
        int updatedRows = postRepository.decreaseCommentCount(post.getId());
        em.flush();
        em.clear();

        // then
        Post savedPost = postRepository.findById(post.getId()).orElseThrow();
        assertThat(updatedRows).isEqualTo(0);
        assertThat(savedPost.getCommentCnt()).isEqualTo(0);
    }

    @Test
    @DisplayName("[API-204] 삭제하면 deleted_yn이 Y가 되고 행은 남는다")
    void deleteComment_softDelete_keepsRow() {
        // given
        Comment comment = new Comment(post, writer, null, "삭제 전 댓글");
        em.persist(comment);

        // when
        commentService.deleteComment(writer.getId(), comment.getId());
        em.flush();
        em.clear();

        // then
        Optional<Comment> result = commentRepository.findByIdAndDeletedYn(comment.getId(), "Y");
        assertThat(result).isPresent();
    }

    @Test
    @DisplayName("[API-204] 대댓글이 있는 댓글을 삭제해도 대댓글은 남는다")
    void deleteComment_withReply_keepsReply() {
        // given
        Comment parent = new Comment(post, writer, null, "부모 댓글");
        em.persist(parent);

        Comment reply = new Comment(post, writer, parent, "대댓");
        em.persist(reply);

        // when
        commentService.deleteComment(writer.getId(), parent.getId());
        em.flush();
        em.clear();

        // then
        Optional<Comment> result = commentRepository.findByIdAndDeletedYn(reply.getId(), "N");
        assertThat(result).isPresent();
    }

    @Test
    @DisplayName("[API-204] 삭제하면 글의 commentCnt가 1 줄어든다")
    void deleteComment_decreasesCommentCount() {
        // given
        Comment comment = new Comment(post, writer, null, "삭제 전 댓글");
        em.persist(comment);
        postRepository.increaseCommentCount(post.getId());

        // when
        commentService.deleteComment(writer.getId(), comment.getId());
        em.flush();
        em.clear();

        // then
        Post savedPost = postRepository.findById(post.getId()).orElseThrow();
        assertThat(savedPost.getCommentCnt()).isEqualTo(0);
    }

    @Test
    @DisplayName("[API-204] 대댓글이 남아 있는 댓글을 삭제해도 commentCnt는 1만 줄어든다")
    void deleteComment_withReply_decreasesCountByOne() {
        // given
        Comment parent = new Comment(post, writer, null, "부모 댓글");
        em.persist(parent);
        postRepository.increaseCommentCount(post.getId());

        Comment reply = new Comment(post, writer, parent, "대댓");
        em.persist(reply);
        postRepository.increaseCommentCount(post.getId());

        // when
        commentService.deleteComment(writer.getId(), parent.getId());
        em.flush();
        em.clear();

        // then
        Post savedPost = postRepository.findById(post.getId()).orElseThrow();
        assertThat(savedPost.getCommentCnt()).isEqualTo(1);
    }

    @Test
    @DisplayName("[API-204] 댓글 삭제 시 대상 댓글에 쓰기 잠금이 걸린다")
    void deleteComment_locksTargetComment() {
        // given
        Comment comment = new Comment(post, writer, null, "삭제 대상");
        em.persist(comment);
        postRepository.increaseCommentCount(post.getId());
        em.flush();
        em.clear();

        // when
        commentService.deleteComment(writer.getId(), comment.getId());

        // then
        Comment target = em.find(Comment.class, comment.getId());
        assertThat(em.getLockMode(target)).isEqualTo(LockModeType.PESSIMISTIC_WRITE);
    }
}
