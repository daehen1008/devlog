package com.ptech.devlog.tag.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ptech.devlog.tag.entity.Tag;

public interface TagRepository extends JpaRepository<Tag, Long>{
	Optional<Tag> findByName(String name);
	List<Tag> findAllByNameIn(Collection<String> names);
}