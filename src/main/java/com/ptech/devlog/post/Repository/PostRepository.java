package com.ptech.devlog.post.Repository;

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
				""",
		countQuery = """
				SELECT COUNT(p) FROM Post p
				WHERE p.status = :status
				AND p.hiddenYn = :hiddenYn
				"""
	)
	
	Page<Post> findBasicFeed(
			@Param("status") PostStatus status,
			@Param("hiddenYn") String hiddenYn,
			Pageable pageable
			);
	// tag 호출시 LOWER 삭제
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
	        AND (:tagName IS NULL OR p.id IN (
				SELECT pt.post.id 
				FROM PostTag pt
				JOIN pt.tag t
				WHERE t.name = :tagName))
	        AND (
	        :keyword IS NULL OR
	        LOWER(p.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
	        LOWER(COALESCE(p.summary, '')) LIKE LOWER(CONCAT('%', :keyword, '%'))
	        )
	        """,
	     // countQuery에서 불필요한 내용 제거 _ tag 호출시 LOWER삭제
	        countQuery = """
	        SELECT COUNT(p) FROM Post p
	        WHERE p.status = :status
	        AND p.hiddenYn = :hiddenYn
	        AND (:categorySlug IS NULL OR p.category.slug = :categorySlug)
	        AND (:username IS NULL OR p.writer.username = :username)
	        AND (:fromDate IS NULL OR p.publishedAt >= :fromDate)
	        AND (:tagName IS NULL OR p.id IN (
				SELECT pt.post.id
				FROM PostTag pt
				JOIN pt.tag t
				WHERE t.name = :tagName))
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
	
	// 카테고리 필터 전용 (다른 검색/태그/작성자/날짜 조건이 없을 때 사용)
	@Query(
	    value = """
	        SELECT p
	        FROM Post p
	        LEFT JOIN FETCH p.writer w
	        LEFT JOIN FETCH p.category c
	        WHERE p.status = :status
	          AND p.hiddenYn = :hiddenYn
	          AND c.slug = :categorySlug
	        """,
	    countQuery = """
	        SELECT COUNT(p.id)
	        FROM Post p
	        JOIN p.category c
	        WHERE p.status = :status
	          AND p.hiddenYn = :hiddenYn
	          AND c.slug = :categorySlug
	        """
	)
	Page<Post> findFeedByCategorySlug(
	    @Param("status") PostStatus status,
	    @Param("hiddenYn") String hiddenYn,
	    @Param("categorySlug") String categorySlug,
	    Pageable pageable
	);	
	
	
	// 메인 글 목록에서 태그로만 검색
	@Query(
			value = """
				SELECT p
				FROM Post p
				LEFT JOIN FETCH p.writer w
				LEFT JOIN FETCH p.category c
				WHERE p.status = :status
				  AND p.hiddenYn = :hiddenYn
				  AND EXISTS (
				      SELECT 1
				      FROM PostTag pt
				      WHERE pt.post.id = p.id
				        AND pt.tag.id = :tagId
				  )
				""",
			countQuery = """
				SELECT COUNT(pt.post.id)
				FROM PostTag pt
				JOIN pt.post p
				WHERE pt.tag.id = :tagId
				  AND p.status = :status
				  AND p.hiddenYn = :hiddenYn
				"""
		)
	
	Page<Post> findFeedByTagIdOnly(
		@Param("status") PostStatus status,
		@Param("hiddenYn") String hiddenYn,
		@Param("tagId") Long tagId,
		Pageable pageable
	);
	
	//
	
	// 태그 + 카테고리 필터 전용 피드 조회
	@Query(
	    value = """
	        SELECT p
	        FROM Post p
	        LEFT JOIN FETCH p.writer w
	        LEFT JOIN FETCH p.category c
	        WHERE p.status = :status
	          AND p.hiddenYn = :hiddenYn
	          AND (:categorySlug IS NULL OR c.slug = :categorySlug)
	          AND EXISTS (
	              SELECT 1
	              FROM PostTag pt
	              WHERE pt.post.id = p.id
	                AND pt.tag.id = :tagId
	          )
	        """,
	    countQuery = """
	        SELECT COUNT(pt.post.id)
	        FROM PostTag pt
	        JOIN pt.post p
	        LEFT JOIN p.category c
	        WHERE pt.tag.id = :tagId
	          AND p.status = :status
	          AND p.hiddenYn = :hiddenYn
	          AND (:categorySlug IS NULL OR c.slug = :categorySlug)
	        """
	)
	Page<Post> searchFeedByTagId(
	        @Param("status") PostStatus status,
	        @Param("hiddenYn") String hiddenYn,
	        @Param("categorySlug") String categorySlug,
	        @Param("tagId") Long tagId,
	        Pageable pageable
	);
	
	@Query("""
		SELECT COUNT(pt.post.id)
		FROM PostTag pt
		JOIN pt.post p
		WHERE pt.tag.id = :tagId
		AND p.status = :status
		AND p.hiddenYn = :hiddenYn
	""")
	
	long countByTagIdOnly(
		@Param("status") PostStatus status,
		@Param("hiddenYn") String hiddenYn,
		@Param("tagId") Long tagId
	);
	
	// find Tag + Category
	@Query(value = """
		SELECT p.post_id
		FROM post p FORCE INDEX (idx_post_feed_cat_latest)
		JOIN post_tag pt ON pt.post_id = p.post_id
		JOIN category c ON c.category_id = p.category_id
		WHERE pt.tag_id = :tagId
		AND c.slug = :categorySlug
		AND p.status = :status
		AND p.hidden_yn = :hiddenYn
		ORDER BY p.published_at DESC, p.post_id DESC
		LIMIT :limit OFFSET :offset
		""", nativeQuery = true)
	List<Long> findPostIdsByTagIdAndCategoryOnly(
		@Param("status") String status,
		@Param("hiddenYn") String hiddenYn,
		@Param("categorySlug") String categorySlug,
		@Param("tagId") Long tagId,
		@Param("limit") int limit,
		@Param("offset") int offset
	);
	
	// Count Tag + Category
	@Query(value = """
		SELECT COUNT(*)
		FROM post p
		JOIN post_tag pt ON pt.post_id = p.post_id
		JOIN category c ON c.category_id = p.category_id
		WHERE pt.tag_id = :tagId
		AND c.slug = :categorySlug
		AND p.status = :status
		AND p.hidden_yn = :hiddenYn
		""", nativeQuery = true)
	
	long countByTagIdAndCategoryOnly(
		@Param("status") String status,
		@Param("hiddenYn") String hiddenYn,
		@Param("categorySlug") String categorySlug,
		@Param("tagId") Long tagId
	);
	
	
	/**
	 * [API-016] 내 글 관리 목록 조회
	 *
	 * - 로그인 회원이 작성한 게시글만 조회
	 * - 삭제된 게시글 제외
	 * - 임시저장, 발행, 비공개 게시글 포함
	 * - 관리자 숨김 처리된 게시글 포함
	 * - 상태별 필터링 및 페이징 지원
	 */
	@Query(
	    value = """
	        SELECT p FROM Post p
	        LEFT JOIN FETCH p.writer
	        LEFT JOIN FETCH p.category
	        WHERE p.writer.id = :writerId
	        AND p.status <> :deletedStatus
	        AND (:status IS NULL OR p.status = :status)
	        """,
	    countQuery = """
	        SELECT COUNT(p) FROM Post p
	        WHERE p.writer.id = :writerId
	        AND p.status <> :deletedStatus
	        AND (:status IS NULL OR p.status = :status)
	        """
	)
	Page<Post> findMyPosts(
	    @Param("writerId") Long writerId,
	    @Param("deletedStatus") PostStatus deletedStatus,
	    @Param("status") PostStatus status,
	    Pageable pageable
	);
	
	// keyword 검색 전용 (FULLTEXT 매칭 + 카운트 분리)
	// AND MATCH(p.title  오류는 IDE 파서 오탐지(기동에는 이상이 없음)
	@Query(
		value = """
			SELECT p.*
			FROM post p
			WHERE p.status = :status
			AND p.hidden_Yn = :hiddenYn
			AND MATCH(p.title, p.summary) AGAINST (:keyword IN BOOLEAN MODE)
			ORDER BY p.published_at DESC, p.post_id DESC
			LIMIT :limit OFFSET :offset
			""",
		nativeQuery = true
	)

	List<Post> searchFeedByFullText(
		@Param("status") String status,
		@Param("hiddenYn") String hiddenYn,
		@Param("keyword") String keyword,
		@Param("limit") int limit,
		@Param("offset") int offset
	);
	
	// AND MATCH(p.title 오류는 IDE 파서 오탐지(기동에는 이상이 없음)
	@Query(
		value = """
			SELECT COUNT(*)
			FROM post p
			WHERE p.status = :status
			AND p.hidden_Yn = 'N'
			AND MATCH(p.title, p.summary) AGAINST (:keyword IN BOOLEAN MODE)
			""",
		nativeQuery = true
	)
	
	long countFeedByFullText(
		@Param("status") String status,
		@Param("keyword") String keyword
	);
	
	// PostService 에서 태그 필터일 때 1차로 조건에 맞는 post_id 목록 뽑고 , 2차로 그 ID에서만 Post,writer,category로 조회
	@Query(
		value = """
		SELECT p.post_id
		FROM post p
		JOIN post_tag pt ON pt.post_id = p.post_id
		WHERE pt.tag_id = :tagId
		AND p.status = :status
		AND p.hidden_yn = :hiddenYn
		ORDER BY p.published_at DESC, p.post_id DESC
		LIMIT :limit OFFSET :offset
		""",
		nativeQuery = true
	)

	List<Long> findPostIdsByTagIdOnly(
		@Param("status") String status,
		@Param("hiddenYn") String hiddenYn,
		@Param("tagId") Long tagId,
		@Param("limit") int limit,
		@Param("offset") int offset
	);

//	@Query(
//		value = """
//		SELECT p.post_id
//		FROM post p
//		JOIN post_tag pt ON pt.post_id = p.post_id
//		LEFT JOIN category c ON c.category_id = p.category_id
//		WHERE pt.tag_id = :tagId
//		AND p.status = :status
//		AND p.hidden_yn = :hiddenYn
//		AND (:categorySlug IS NULL OR c.slug = :categorySlug)
//		ORDER BY p.published_at DESC, p.post_id DESC
//		LIMIT :limit OFFSET :offset
//		""",
//		nativeQuery = true
//	)
//
//	List<Long> findPostIdsByTagIdAndCategory(
//		@Param("status") String status,
//		@Param("hiddenYn") String hiddenYn,
//		@Param("categorySlug") String categorySlug,
//		@Param("tagId") Long tagId,
//		@Param("limit") int limit,
//		@Param("offset") int offset
//	);	
	
	@Query("""
		SELECT DISTINCT p
		FROM Post p
		LEFT JOIN FETCH p.writer w
		LEFT JOIN FETCH p.category c
		WHERE p.id IN :ids
	""")
	List<Post> findAllWithWriterAndCategoryByIdIn(@Param("ids") List<Long> ids);	
	
	
	/**
	 * [API-416] 관리자 글 목록 조회
	 *
	 * - 삭제된 글 제외, 숨김 글 포함
	 * - keyword가 null이면 전체, 있으면 제목 또는 본문 검색
	 * - 작성자는 fetch join으로 같이 조회 (N+1 방지)
	 * - content는 LONGTEXT라 LOWER를 쓰지 않음 (DB 콜레이션이 대소문자를 구분하지 않음)
	 */
	@Query(
	    value = """
	        SELECT p FROM Post p
	        JOIN FETCH p.writer
	        WHERE p.status <> :deletedStatus
	        AND (:keyword IS NULL
	             OR p.title LIKE CONCAT('%', :keyword, '%')
	             OR p.content LIKE CONCAT('%', :keyword, '%'))
	        """,
	    countQuery = """
	        SELECT COUNT(p) FROM Post p
	        WHERE p.status <> :deletedStatus
	        AND (:keyword IS NULL
	             OR p.title LIKE CONCAT('%', :keyword, '%')
	             OR p.content LIKE CONCAT('%', :keyword, '%'))
	        """
	)
	Page<Post> searchForAdmin(
	    @Param("deletedStatus") PostStatus deletedStatus,
	    @Param("keyword") String keyword,
	    Pageable pageable
	);

	@Modifying(clearAutomatically = true, flushAutomatically = true)
	@Query("update Post p set p.viewCnt = p.viewCnt + 1 where p.id = :postId")
	void incrementViewCnt(@Param("postId") Long postId);
	
	List<Post> findAllByWriterIdAndStatusNotAndHiddenYnNot(Long writerId, PostStatus status, String hiddenYn);

	@Modifying
	@Query("UPDATE Post p "
			+ "SET p.likeCnt = p.likeCnt + 1 "
			+ "WHERE p.id = :postId")
	int increaseLikeCount(@Param("postId") Long postId);

	@Query("SELECT p.likeCnt "
			+ "FROM Post p "
			+ "WHERE p.id = :postId")
	int findLikeCountById(@Param("postId") Long postId);

	@Modifying
	@Query("UPDATE Post p "
			+ "SET p.likeCnt = p.likeCnt - 1 "
			+ "WHERE p.id = :postId "
			+ "AND p.likeCnt > 0")
	int decreaseLikeCount(@Param("postId") Long postId);

	@Modifying
	@Query("UPDATE Post p "
			+ "SET p.commentCnt = p.commentCnt + 1 "
			+ "WHERE p.id = :postId")
	int increaseCommentCount(@Param("postId") Long postId);

	@Modifying
	@Query("UPDATE Post p "
			+ "SET p.commentCnt = p.commentCnt - 1 "
			+ "WHERE p.id = :postId "
			+ "AND p.commentCnt > 0")
	int decreaseCommentCount(@Param("postId") Long postId);
}
