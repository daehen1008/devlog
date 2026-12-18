package com.ptech.devlog.reaction.service;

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
import org.springframework.transaction.support.TransactionTemplate;

import com.ptech.devlog.category.entity.Category;
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.post.entity.Post;
import com.ptech.devlog.post.entity.PostStatus;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@SpringBootTest(properties = "spring.jpa.hibernate.ddl-auto=none")
class ReactionConcurrencyTest {
    @Autowired
    private ReactionService reactionService;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @PersistenceContext
    private EntityManager em;

    private Long loginMemberId;
    private Long postId;
    private Long categoryId;

    @BeforeEach
    void setUp() {
        // 두 작업 스레드가 같은 데이터를 조회할 수 있도록 준비 단계에서 커밋한다.
        transactionTemplate.executeWithoutResult(status -> {
            Member member = Member.builder()
                    .email("concurrency-test@example.com")
                    .password("encoded-password")
                    .username("concurrencyTestUser")
                    .nickname("동시성테스트회원")
                    .build();

            em.persist(member);

            loginMemberId = member.getId();

            Category category = Category.builder()
                    .name("동시성테스트카테고리")
                    .slug("like-concurrency-test")
                    .build();

            em.persist(category);

            categoryId = category.getId();

            Post post = Post.builder()
                    .writer(member)
                    .category(category)
                    .title("좋아요 동시성 테스트 게시글")
                    .content("동시성 테스트용 게시글입니다.")
                    .status(PostStatus.PUBLISHED)
                    .build();

            em.persist(post);

            postId = post.getId();
        });
    }

    @AfterEach
    void tearDown() {
        if (postId == null) {
            return;
        }

        transactionTemplate.executeWithoutResult(status -> {
            em.createQuery("""
                    delete from PostLike pl
                    where pl.post.id = :postId
                    and pl.member.id = :memberId
                    """)
                .setParameter("postId", postId)
                .setParameter("memberId", loginMemberId)
                .executeUpdate();

            em.createQuery("""
                    delete from Bookmark b
                    where b.post.id = :postId
                    and b.member.id = :memberId
                    """)
                .setParameter("postId", postId)
                .setParameter("memberId", loginMemberId)
                .executeUpdate();

            em.createQuery("delete from Post p where p.id = :id")
                .setParameter("id", postId)
                .executeUpdate();

            em.createQuery("delete from Category c where c.id = :id")
                .setParameter("id", categoryId)
                .executeUpdate();

            em.createQuery("delete from Member m where m.id = :id")
                .setParameter("id", loginMemberId)
                .executeUpdate();
        });
    }

    @Test
    @DisplayName("[API-107] 같은 회원이 동시에 두 번 요청해도 좋아요는 1건만 저장되고 다른 하나는 409 ALREADY_LIKED")
    void like_sameMemberConcurrently_savesOnlyOnce() throws Exception {
        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch startLatch = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Callable<String> task = () -> {
                readyLatch.countDown();

                assertThat(startLatch.await(5, TimeUnit.SECONDS)).isTrue();

                try {
                    var result = reactionService.like(loginMemberId, postId);

                    assertThat(result.liked()).isTrue();
                    assertThat(result.likeCount()).isEqualTo(1);

                    return "SUCCESS";
                } catch (BusinessException e) {
                    assertThat(e.getErrorCode()
                                .getStatus()
                                .value())
                                .isEqualTo(409);

                    return e.getErrorCode().name();
                }
            };

            var a = executor.submit(task);
            var b = executor.submit(task);

            assertThat(readyLatch.await(5, TimeUnit.SECONDS)).isTrue();

            System.out.println("메인 스레드 출발 신호");

            startLatch.countDown();

            var results = List.of(a.get(), b.get());

            assertThat(results).containsExactlyInAnyOrder("SUCCESS", "ALREADY_LIKED");
        }

        long savedLikes = em.createQuery("select count(pl) from PostLike pl where pl.post.id = :postId",Long.class)
                .setParameter("postId", postId)
                .getSingleResult();

        Post post = em.find(Post.class, postId);

        assertThat(savedLikes).isEqualTo(1L);

        assertThat(post.getLikeCnt()).isEqualTo(1);
    }

    @Test
    @DisplayName("[API-109] 같은 회원이 동시에 두 번 요청해도 북마크는 1건만 저장되고 다른 하나는 409 ALREADY_BOOKMARKED")
    void bookmark_sameMemberConcurrently_savesOnlyOnce() throws Exception {
        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch startLatch = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newFixedThreadPool(2)) {
            Callable<String> task = () -> {
                readyLatch.countDown();

                assertThat(startLatch.await(5, TimeUnit.SECONDS)).isTrue();

                try {
                    var result = reactionService.bookmark(loginMemberId, postId);

                    assertThat(result.bookmarked()).isTrue();

                    return "SUCCESS";
                } catch (BusinessException e) {
                    assertThat(e.getErrorCode()
                                .getStatus()
                                .value())
                                .isEqualTo(409);

                    return e.getErrorCode().name();
                }
            };

            var a = executor.submit(task);
            var b = executor.submit(task);

            assertThat(readyLatch.await(5, TimeUnit.SECONDS)).isTrue();

            System.out.println("메인 스레드 출발 신호");

            startLatch.countDown();

            var results = List.of(a.get(), b.get());

            assertThat(results).containsExactlyInAnyOrder("SUCCESS", "ALREADY_BOOKMARKED");
        }

        long savedBookmarks = em.createQuery(
                "select count(b) from Bookmark b where b.post.id = :postId and b.member.id = :memberId", Long.class)
                .setParameter("postId", postId)
                .setParameter("memberId", loginMemberId)
                .getSingleResult();

        assertThat(savedBookmarks).isEqualTo(1L);
    }
}
