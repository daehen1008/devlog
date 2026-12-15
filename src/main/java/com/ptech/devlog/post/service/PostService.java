//package com.ptech.devlog.post.service;
//
//import org.springframework.stereotype.Service;
//import org.springframework.transaction.annotation.Transactional;
//
//import lombok.RequiredArgsConstructor;
//
///**
// * 게시글 피드·상세·작성·수정·상태 변경·삭제·같은 카테고리의 글 (API-101 ~ 106, 111) + 관리자 글 숨김 (API-411)
// * - 조회수 중복 방지: POST_VIEW (POST_ID, VIEWER_KEY, VIEW_DATE) UNIQUE
// * - 카운트 증가: UPDATE ... SET VIEW_CNT = VIEW_CNT + 1 (@Modifying @Query)
// *
// * 조회 메서드는 클래스 기본값(readOnly = true)을 따르고,
// * 저장·수정·삭제 메서드에는 @Transactional을 따로 붙인다.
// */
//@Service
//@RequiredArgsConstructor
//@Transactional(readOnly = true)
//public class PostService {
//    // TODO: Repository 주입 후 컨트롤러의 TODO에 적힌 메서드를 구현
//}

package com.ptech.devlog.post.service;

import com.ptech.devlog.category.entity.Category;
import com.ptech.devlog.category.repository.CategoryRepository;
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.global.response.PageResponse;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.repository.MemberRepository;
import com.ptech.devlog.post.dto.PostDto;
import com.ptech.devlog.post.entity.Post;
import com.ptech.devlog.post.entity.PostStatus;
import com.ptech.devlog.post.entity.PostView;
import com.ptech.devlog.post.Repository.PostRepository;
import com.ptech.devlog.post.Repository.PostViewRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private final PostRepository postRepository;
    private final PostViewRepository postViewRepository;
    private final MemberRepository memberRepository;
    private final CategoryRepository categoryRepository;
    
    public PageResponse<PostDto.FeedItem> getFeed(
		String sort,
		String period,
		String category,
		String tag,
		String keyword,
		String username,
		int page,
		int size){
    		int pageIndex = Math.max(page - 1, 0);
    		boolean isPopular = "popular".equalsIgnoreCase(sort);
    		Sort sortSpec = isPopular
    			? Sort.by(Sort.Direction.DESC, "viewCnt", "id")
    			: Sort.by(Sort.Direction.DESC, "publishedAt", "id");

    		LocalDateTime fromDate = null;
        
    		if(isPopular){
    			LocalDateTime now = LocalDateTime.now();
    			if("week".equalsIgnoreCase(period)) {
    				fromDate = now.minusDays(7);
    			}else if("month".equalsIgnoreCase(period)) {
    				fromDate = now.minusDays(30);
    			}
    		}

			String normalizedCategory = (category == null || category.isBlank()) ? null : category.trim();
			String normalizedUsername = (username == null || username.isBlank()) ? null : username.trim();
			String normalizedKeyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
			
			Pageable pageable = PageRequest.of(pageIndex, size, sortSpec);
			Page<Post> postPage = postRepository.searchFeed(
				PostStatus.PUBLISHED,
				"N",
				normalizedCategory,
				normalizedUsername,
				fromDate,
				normalizedKeyword,
				pageable
			);

			List<PostDto.FeedItem> items = postPage.getContent().stream()
                .map(PostDto.FeedItem::from)
                .toList();
			
			return new PageResponse<>(
				items,
				postPage.getNumber() + 1,
				postPage.getSize(),
				postPage.getTotalElements(),
				postPage.getTotalPages(),
				postPage.isLast()
			);
    	}

    @Transactional
    public PostDto.DetailResponse getPost(Long postId, Long loginMemberId, String viewerKey) {
        Post post = postRepository.findByIdAndStatusNot(postId, PostStatus.DELETED)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));

        boolean isAuthor = loginMemberId != null && post.isWrittenBy(loginMemberId);
        LocalDate today = LocalDate.now();

        if (!isAuthor && viewerKey != null && !viewerKey.isBlank()) {
            boolean alreadyViewed = postViewRepository.existsByPostAndViewerKeyAndViewDate(post, viewerKey, today);
            if (!alreadyViewed) {
                Member viewer = loginMemberId != null
                        ? memberRepository.findById(loginMemberId).orElse(null)
                        : null;

                PostView postView = PostView.builder()
                        .post(post)
                        .member(viewer)
                        .viewerKey(viewerKey)
                        .viewDate(today)
                        .build();
                postViewRepository.save(postView);
                postRepository.incrementViewCnt(post.getId());
            }
        }

        Post refreshed = postRepository.findByIdAndStatusNot(postId, PostStatus.DELETED)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));
        return PostDto.DetailResponse.from(refreshed);
    }

    @Transactional
    public PostDto.CreateResponse createPost(Long loginMemberId, PostDto.CreateRequest request) {
        Member writer = memberRepository.findById(loginMemberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        Category category = findCategoryIfPresent(request.categoryId());

        Post post = Post.builder()
                .writer(writer)
                .category(category)
                .title(request.title())
                .content(request.content())
                .summary(request.summary())
                .thumbnailUrl(request.thumbnailUrl())
                .status(request.status())
                .build();

        Post saved = postRepository.save(post);
        return PostDto.CreateResponse.from(saved);
    }

    @Transactional
    public PostDto.IdResponse updatePost(Long loginMemberId, Long postId, PostDto.UpdateRequest request) {
        Post post = postRepository.findByIdAndStatusNot(postId, PostStatus.DELETED)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));

        validateOwner(loginMemberId, post);
        Category category = findCategoryIfPresent(request.categoryId());

        post.update(
                category,
                request.title(),
                request.content(),
                request.summary(),
                request.thumbnailUrl()
        );
        return new PostDto.IdResponse(post.getId());
    }

    @Transactional
    public PostDto.StatusResponse changeStatus(Long loginMemberId, Long postId, PostDto.StatusChangeRequest request) {
        Post post = postRepository.findByIdAndStatusNot(postId, PostStatus.DELETED)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));

        validateOwner(loginMemberId, post);
        post.changeStatus(request.status());
        return PostDto.StatusResponse.from(post);
    }

    @Transactional
    public Void deletePost(Long loginMemberId, Long postId) {
        Post post = postRepository.findByIdAndStatusNot(postId, PostStatus.DELETED)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));

        validateOwner(loginMemberId, post);
        post.softDelete();
        return null;
    }

    private Category findCategoryIfPresent(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CATEGORY_NOT_AVAILABLE));
    }

    private void validateOwner(Long loginMemberId, Post post) {
        if (loginMemberId == null || !post.isWrittenBy(loginMemberId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
    }
    
    private Member validateAdmin(Long loginMemberId) {
    	if(loginMemberId == null) {
    		throw new BusinessException(ErrorCode.FORBIDDEN);
    	}
    	Member member = memberRepository.findById(loginMemberId)
    									.orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
    	String roleName = member.getRole() != null ? member.getRole().toString().toUpperCase() : "";
    	if(!roleName.contains("ADMIN")) {
    		throw new BusinessException(ErrorCode.FORBIDDEN);
    	}
    	return member;
    }
    
    @Transactional
    public PostDto.StatusResponse toggleHidePost(Long loginMemberId, Long postId) {
    	Member admin = validateAdmin(loginMemberId);
    	Post post= postRepository.findByIdAndStatusNot(postId, PostStatus.DELETED)
    							 .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));
    	if(post.isHidden()) {
    		post.unhide();
    	}else {
    		post.hide();
    	}
    	return PostDto.StatusResponse.from(post);
    }
}