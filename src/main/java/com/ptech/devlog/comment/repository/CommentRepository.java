package com.ptech.devlog.comment.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ptech.devlog.comment.entity.Comment;

public interface CommentRepository extends JpaRepository<Comment, Long> {

    /** 삭제 여부까지 맞는 댓글 조회 (삭제 안 된 댓글만 찾을 때 deletedYn = "N") */
    Optional<Comment> findByIdAndDeletedYn(Long id, String deletedYn);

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
}
