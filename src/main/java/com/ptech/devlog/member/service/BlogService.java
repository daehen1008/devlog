package com.ptech.devlog.member.service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode; // 실제 ErrorCode 패키지에 맞게 확인
import com.ptech.devlog.member.dto.BlogDto;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.repository.MemberRepository;
import com.ptech.devlog.post.Repository.PostRepository;
import com.ptech.devlog.post.entity.Post;
import com.ptech.devlog.post.entity.PostStatus;
import com.ptech.devlog.tag.entity.Tag;
import com.ptech.devlog.tag.entity.PostTag;
import com.ptech.devlog.tag.repository.PostTagRepository;

import lombok.RequiredArgsConstructor;

/**
 * 블로그 정보·블로그 글 목록 (API-021 ~ 022)
 * 조회 메서드는 클래스 기본값(readOnly = true)을 따르고,
 * 저장·수정·삭제 메서드에는 @Transactional을 따로 붙인다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BlogService {

	private final MemberRepository memberRepository;
	private final PostRepository postRepository;
	private final PostTagRepository postTagRepository;

	public BlogDto.BlogInfoResponse getBlog(String username){
		Member member = memberRepository.searchForAdmin(username, null, null, Pageable.unpaged())
										.getContent().stream()
										.filter(m -> username.equals(m.getUsername()))
										.findAny()
										.orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
		
		// 탈퇴 회원 필드가 있다면 함께 체크(Ex: member.isDeleted() 혹은 status)
		List<Post> posts = postRepository.findAllByWriterIdAndStatusNotAndHiddenYnNot(member.getId(),PostStatus.DELETED,"Y");
		
		Map<String, Long> tagMap = new LinkedHashMap<>();
		if(!posts.isEmpty()) {
			List<Long> postIds = posts.stream()
									  .map(Post::getId)
									  .toList();
			
			List<PostTag> postTags = postTagRepository.findAllByPostIdIn(postIds);
			for(PostTag postTag : postTags) {
				Tag tag = postTag.getTag();
				if(tag != null && tag.getName() != null) {
					String tagName = tag.getName();
					tagMap.put(tagName, tagMap.getOrDefault(tagName, 0L) + 1L);
				}
			}
		}
		
		List<BlogDto.TagCount> tags = tagMap.entrySet().stream()
													   .map(entry -> new BlogDto.TagCount(entry.getKey(), entry.getValue()))
													   .toList();
		return new BlogDto.BlogInfoResponse(
						   member.getUsername(),
						   member.getNickname(),
						   member.getBio(),
						   member.getProfileImageUrl(),
						   posts.size(),
						   tags);
	}
}