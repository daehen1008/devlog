package com.ptech.devlog.like.repository;

import com.ptech.devlog.like.entity.PostLike;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PostLikeRepository extends JpaRepository<PostLike, Long>{
    boolean existsByPost_IdAndMember_Id(Long postId, Long memberId);

    Optional<PostLike> findByPost_IdAndMember_Id(Long postId, Long memberId);
}
