package com.ptech.devlog.bookmark.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ptech.devlog.bookmark.entity.Bookmark;

public interface BookmarkRepository extends JpaRepository<Bookmark, Long> {

    boolean existsByPost_IdAndMember_Id(Long postId, Long memberId);

    Optional<Bookmark> findByPost_IdAndMember_Id(Long postId, Long memberId);

}
