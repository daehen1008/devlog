package com.ptech.devlog.post.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ptech.devlog.post.entity.Post;
import com.ptech.devlog.post.entity.PostStatus;
import com.ptech.devlog.tag.entity.Tag;

public interface PostRepository extends JpaRepository<Post, Long> {
	
	Optional<Post> findByIdAndStatusNot(Long id, PostStatus status);
	
	Page<Post> findAllByStatusAndHiddenYn(PostStatus status, String hiddenYn, Pageable pageable);
	
	@Query(
		value = """
			SELECT p FROM Post p
	        LEFT JOIN FETCH p.writer w
	        LEFT JOIN FETCH p.category c
	        WHERE p.status = :status
	        AND p.hiddenYn = :hiddenYn
	        AND (:categorySlug IS NULL OR c.slug = :categorySlug)
	        AND (:username IS NULL OR w.username = :username)
	        AND (:fromDate IS NULL OR p.publishedAt >= :fromDate)
	        AND (:tagName IS NULL OR EXISTS (
				SELECT 1 FROM PostTag pt
				JOIN pt.tag t
				WHERE pt.post = p AND LOWER(t.name) = :tagName))
	        AND (
	        :keyword IS NULL OR
	        LOWER(p.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
	        LOWER(COALESCE(p.summary, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
	        )
	        """,
	        countQuery = """
	        SELECT COUNT(p) FROM Post p
	        LEFT JOIN p.writer w
	        LEFT JOIN p.category c
	        WHERE p.status = :status
	        AND p.hiddenYn = :hiddenYn
	        AND (:categorySlug IS NULL OR c.slug = :categorySlug)
	        AND (:username IS NULL OR w.username = :username)
	        AND (:fromDate IS NULL OR p.publishedAt >= :fromDate)
	        AND (:tagName IS NULL OR EXISTS (
	        	SELECT 1 FROM PostTag pt
	        	JOIN pt.tag t
	        	WHERE pt.post = p AND LOWER(t.name) = : tagName))
	        AND (
	        :keyword IS NULL OR
	        LOWER(p.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
	        LOWER(COALESCE(p.summary, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
	        )
	        """
	)
	
	Page<Post> searchFeed(
        @Param("status") PostStatus status,
        @Param("hiddenYn") String hiddenYn,
        @Param("categorySlug") String categorySlug,
        @Param("username") String username,
        @Param("fromDate") LocalDateTime fromDate,
        @Param("tagName") String tagName,
        @Param("keyword") String keyword,
        Pageable pageable
    );
	
	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("update Post p set p.viewCnt = p.viewCnt + 1 where p.id = :postId")
	void incrementViewCnt(@Param("postId") Long postId);
	
	List<Post> findAllByWriterIdAndStatusNotAndHiddenYnNot(Long writerId, PostStatus status, String hiddenYn);
}