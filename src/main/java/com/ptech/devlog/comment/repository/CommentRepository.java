package com.ptech.devlog.comment.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ptech.devlog.comment.entity.Comment;

import jakarta.persistence.LockModeType;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    /** 삭제 여부까지 맞는 댓글 조회 (삭제 안 된 댓글만 찾을 때 deletedYn = "N") */
    Optional<Comment> findByIdAndDeletedYn(Long id, String deletedYn);

    /** 대댓글 작성과 댓글 삭제 시 대상 댓글을 먼저 잠근 뒤 게시글을 갱신한다. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Comment> findForUpdateByIdAndDeletedYn(Long id, String deletedYn);

    /**
     * [API-417] 관리자 댓글 목록 조회
     *
     * - 삭제된 댓글 제외, 숨김 댓글과 대댓글 포함
     * - keyword가 null이면 전체, 있으면 댓글 내용 검색
     * - 작성자는 fetch join으로 같이 조회 (N+1 방지)
     */
    @Query(
        value = """
            SELECT c FROM Comment c
            JOIN FETCH c.writer
            WHERE c.deletedYn = 'N'
            AND (:keyword IS NULL OR c.content LIKE CONCAT('%', :keyword, '%'))
            """,
        countQuery = """
            SELECT COUNT(c) FROM Comment c
            WHERE c.deletedYn = 'N'
            AND (:keyword IS NULL OR c.content LIKE CONCAT('%', :keyword, '%'))
            """
    )
    Page<Comment> searchForAdmin(@Param("keyword") String keyword, Pageable pageable);

    /**
     * [API-201] 게시글의 일반 댓글 목록 조회
     *
     * - 일반 댓글을 기준으로 페이징
     * - 삭제된 일반 댓글도 삭제되지 않은 대댓글이 남아 있으면 포함
     * - 작성자는 fetch join으로 함께 조회 (N+1 방지)
     */
    @Query(
        value = """
            SELECT c FROM Comment c
            JOIN FETCH c.writer
            WHERE c.post.id = :postId
            AND c.parent IS NULL
            AND (
                c.deletedYn = 'N'
                OR EXISTS (
                    SELECT 1 FROM Comment r
                    WHERE r.parent = c
                    AND r.deletedYn = 'N'
                )
            )
            """,
        countQuery = """
            SELECT COUNT(c) FROM Comment c
            WHERE c.post.id = :postId
            AND c.parent IS NULL
            AND (
                c.deletedYn = 'N'
                OR EXISTS (
                    SELECT 1 FROM Comment r
                    WHERE r.parent = c
                    AND r.deletedYn = 'N'
                )
            )
            """
    )
    Page<Comment> findRootCommentsByPostId(@Param("postId") Long postId, Pageable pageable);
    
    /**
     * [API-201] 대댓글 목록 조회
     *
     * - 지정한 부모 댓글들의 대댓글을 한 번에 조회
     * - 삭제된 대댓글 제외, 작성일 오름차순 정렬
     */
    @Query("""
    	    SELECT r FROM Comment r
    	    JOIN FETCH r.writer
    	    WHERE r.parent.id IN :parentIds
    	    AND r.deletedYn = 'N'
    	    ORDER BY r.createdAt ASC, r.id ASC
    	    """)
    List<Comment> findRepliesByParentIds(@Param("parentIds") List<Long> parentIds);
}
