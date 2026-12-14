package com.ptech.devlog.post.Repository;


import org.springframework.data.jpa.repository.JpaRepository;
import com.ptech.devlog.post.entity.Post;
import com.ptech.devlog.post.entity.PostView;
import java.time.LocalDate;

public interface PostViewRepository extends JpaRepository<PostView, Long>{
	boolean existsByPostAndViewerKeyAndViewDate(Post post, String viewerKey, LocalDate viewDate);
}