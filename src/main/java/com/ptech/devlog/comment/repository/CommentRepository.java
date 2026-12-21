package com.ptech.devlog.comment.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ptech.devlog.comment.entity.Comment;

public interface CommentRepository extends JpaRepository<Comment, Long> {
}
