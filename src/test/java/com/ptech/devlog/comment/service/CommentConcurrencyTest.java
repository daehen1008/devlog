package com.ptech.devlog.comment.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import com.ptech.devlog.comment.entity.Comment;
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.post.Repository.PostRepository;
import com.ptech.devlog.post.entity.Post;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=none")
@ActiveProfiles("test")
class CommentConcurrencyTest {

    @Autowired
    private CommentService commentService;

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @PersistenceContext
    private EntityManager em;

    private Long loginMemberId;
    private Long postId;
    private Long commentId;

    @BeforeEach
    void setUp() {
        // 두 스레드가 같은 데이터를 볼 수 있도록 테스트 시작 전에 커밋한다.
        transactionTemplate.executeWithoutResult(status -> {
            Member writer = Member.builder()
                    .email("delete-concurrency@example.com")
                    .password("encoded-password")
                    .username("deleteTestUser")
                    .nickname("댓글삭제테스트회원")
                    .build();
            em.persist(writer);
            loginMemberId = writer.getId();

            Post post = Post.builder()
                    .writer(writer)
                    .title("댓글 동시 삭제 테스트 게시글")
                    .content("동시성 테스트용 게시글입니다.")
                    .build();
            em.persist(post);
            postId = post.getId();

            Comment target = new Comment(post, writer, null, "삭제 대상 댓글");
            em.persist(target);
            commentId = target.getId();
            postRepository.increaseCommentCount(postId);

            // 댓글이 하나뿐이면 0에서 감소가 멈춰 중복 차감을 놓칠 수 있다.
            Comment remaining = new Comment(post, writer, null, "남아 있어야 하는 댓글");
            em.persist(remaining);
            postRepository.increaseCommentCount(postId);
        });
    }

    @AfterEach
    void tearDown() {
        if (postId == null) {
            return;
        }

        transactionTemplate.executeWithoutResult(status -> {
            // 외래 키를 참조하는 댓글부터 테스트 데이터를 정리한다.
            em.createQuery("DELETE FROM Comment c WHERE c.post.id = :postId")
                    .setParameter("postId", postId)
                    .executeUpdate();

            em.createQuery("DELETE FROM Post p WHERE p.id = :postId")
                    .setParameter("postId", postId)
                    .executeUpdate();

            em.createQuery("DELETE FROM Member m WHERE m.id = :memberId")
                    .setParameter("memberId", loginMemberId)
                    .executeUpdate();
        });
    }

    @Test
    @DisplayName("[API-204] 같은 댓글을 동시에 삭제하면 한 번만 성공하고 댓글 수가 1 감소한다")
    void deleteComment_concurrently_decreasesCountOnlyOnce() throws Exception {
        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch startLatch = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Callable<String> task = () -> {
                readyLatch.countDown();
                assertThat(startLatch.await(5, TimeUnit.SECONDS)).isTrue();

                try {
                    commentService.deleteComment(loginMemberId, commentId);
                    return "SUCCESS";
                } catch (BusinessException e) {
                    assertThat(e.getErrorCode().getStatus().value())
                            .isEqualTo(404);
                    return e.getErrorCode().name();
                }
            };

            var a = executor.submit(task);
            var b = executor.submit(task);

            assertThat(readyLatch.await(5, TimeUnit.SECONDS)).isTrue();
            startLatch.countDown();

            var results = List.of(a.get(), b.get());
            assertThat(results).containsExactlyInAnyOrder("SUCCESS", "COMMENT_NOT_FOUND");
        }

        Post savedPost = em.find(Post.class, postId);
        assertThat(savedPost.getCommentCnt()).isEqualTo(1);
    }
}
