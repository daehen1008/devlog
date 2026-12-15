package com.ptech.devlog.tag.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ptech.devlog.tag.entity.PostTag;

public interface PostTagRepository extends JpaRepository<PostTag, Long> {

	List<PostTag> findAllByPostIdIn(Collection<Long> postIds);
	List<PostTag> findAllByPostId(Long postId);
	
	void deleteAllByPostId(Long postId);
}