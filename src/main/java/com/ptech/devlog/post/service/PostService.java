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

import com.ptech.devlog.admin.dto.AdminDto;
import com.ptech.devlog.bookmark.repository.BookmarkRepository;
import com.ptech.devlog.category.entity.Category;
import com.ptech.devlog.category.repository.CategoryRepository;
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.global.response.PageResponse;
import com.ptech.devlog.like.repository.PostLikeRepository;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.repository.MemberRepository;
import com.ptech.devlog.post.dto.PostDto;
import com.ptech.devlog.post.entity.Post;
import com.ptech.devlog.post.entity.PostStatus;
import com.ptech.devlog.post.entity.PostView;
import com.ptech.devlog.tag.entity.PostTag;
import com.ptech.devlog.tag.entity.Tag;
import com.ptech.devlog.post.Repository.PostRepository;
import com.ptech.devlog.post.Repository.PostViewRepository;
import com.ptech.devlog.tag.repository.PostTagRepository;
import com.ptech.devlog.tag.repository.TagRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private final PostRepository postRepository;
    private final PostViewRepository postViewRepository;
    private final MemberRepository memberRepository;
    private final CategoryRepository categoryRepository;
    private final PostTagRepository postTagRepository;
    private final TagRepository tagRepository;
    private final BookmarkRepository bookmarkRepository;
    private final PostLikeRepository postLikeRepository;

    private static final long TAG_PAGE_IDS_CACHE_TTL_MS = 30_000L; // TTL 페이지ID 30초
    private static final long TAG_COUNT_CACHE_TTL_MS = 300_000; // TTL 카운트 300초
    
    private record TagCountKey(Long tagId, String category) {}
    private record TagPageKey(Long tagId, String category, int limit, int offset) {}
    private record CachedCount(long value, long expiresAtMs) {}
    private record CachedPageIds(List<Long> ids, long expiresAtMs) {}
    private final Map<TagCountKey, CachedCount> tagCountCache = new ConcurrentHashMap<>();
    private final Map<TagPageKey, CachedPageIds> tagPageIdsCache = new ConcurrentHashMap<>();
    
    // 카운트 캐시 조회
    private long getCachedTagCount(Long tagId, String categorySlug) {
        long now = System.currentTimeMillis();
        TagCountKey key = new TagCountKey(tagId, categorySlug);
        CachedCount cached = tagCountCache.get(key);
        if (cached != null && cached.expiresAtMs() > now) {
            return cached.value();
        }
        long count = (categorySlug == null)
                ? postRepository.countByTagIdOnly(PostStatus.PUBLISHED, "N", tagId)
                : postRepository.countByTagIdAndCategoryOnly(
                        PostStatus.PUBLISHED.name(), "N", categorySlug, tagId);
        tagCountCache.put(key, new CachedCount(count, now + TAG_COUNT_CACHE_TTL_MS));
        return count;
    }
    
    // 태그 캐시 조회
    private List<Long> getCachedTagPageIds(Long tagId, String categorySlug, int limit, int offset) {
        long now = System.currentTimeMillis();
        TagPageKey key = new TagPageKey(tagId, categorySlug, limit, offset);
        CachedPageIds cached = tagPageIdsCache.get(key);
        if (cached != null && cached.expiresAtMs() > now) {
            return cached.ids();
        }
        List<Long> ids = (categorySlug == null)
                ? postRepository.findPostIdsByTagIdOnly(
                        PostStatus.PUBLISHED.name(), "N", tagId, limit, offset)
                : postRepository.findPostIdsByTagIdAndCategoryOnly(
                        PostStatus.PUBLISHED.name(), "N", categorySlug, tagId, limit, offset);
        tagPageIdsCache.put(key, new CachedPageIds(ids, now + TAG_PAGE_IDS_CACHE_TTL_MS));
        return ids;
    }
    
    private void clearTagCaches() {
    	tagCountCache.clear();
    	tagPageIdsCache.clear();
    }
    
    // GetFeed
    public PageResponse<PostDto.FeedItem> getFeed(
    	String sort,
        String period,
        String category,
        String tag,
        String keyword,
        String username,
        int page,
        int size) {
    		long t0 = System.nanoTime();
    		int pageIndex = Math.max(page - 1, 0);
    		boolean isPopular = "popular".equalsIgnoreCase(sort);
    		Sort sortSpec = isPopular
                ? Sort.by(Sort.Direction.DESC, "viewCnt", "id")
                : Sort.by(Sort.Direction.DESC, "publishedAt", "id");

    		LocalDateTime fromDate = null;

    		if (isPopular) {
    			LocalDateTime now = LocalDateTime.now();
    			if ("week".equalsIgnoreCase(period)) {
    				fromDate = now.minusDays(7);
    			} else if ("month".equalsIgnoreCase(period)) {
    				fromDate = now.minusDays(30);
    			}
    		}

	        String trimmedCategory = (category == null) ? null : category.trim();
	        String normalizedCategory = (trimmedCategory == null || trimmedCategory.isBlank() || "all".equalsIgnoreCase(trimmedCategory))
                ? null
                : trimmedCategory;
	        String normalizedUsername = (username == null || username.isBlank()) ? null : username.trim();
	        String normalizedKeyword = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
	        String normalizedTag = (tag == null || tag.isBlank())
                ? null : tag.replaceFirst("^#+", "").trim().toLowerCase();

	        Pageable pageable = PageRequest.of(pageIndex, size, sortSpec);

	        // searchFeed에서 나눠 호출하도록 교체
	        boolean hasOtherFilter = normalizedCategory != null
	                || normalizedUsername != null
	                || fromDate != null
	                || normalizedTag != null;

	        // 1. 어떤 조회 경로(FullText/searchFeed/BasicFeed)를 탔는지 구분용
	        String branch = (normalizedKeyword != null && !hasOtherFilter) ? "FULLTEXT"
	                : (hasOtherFilter || normalizedKeyword != null) ? "SEARCH" : "BASIC";
	
	        // 검색 방법이 갈리는 분기
	        Page<Post> postPage;
	        if (normalizedTag != null && normalizedUsername == null && fromDate == null && normalizedKeyword == null) {
				// 태그 문자열 조인 대신 tagId를 먼저 조회해 서브쿼리 조인 비용을 줄임
				Long tagId = tagRepository.findByName(normalizedTag).map(Tag::getId).orElse(null);
				
				if (tagId == null) {
					postPage = Page.empty(pageable);
				} else if (!isPopular) {
					int limit = pageable.getPageSize();
					int offset = (int) pageable.getOffset();
				
					// 1단계: 조건에 맞는 post_id 페이징 목록만 조회
					long tIdsStart = System.nanoTime();
					List<Long> pageIds = getCachedTagPageIds(tagId, normalizedCategory, limit, offset);
					long tIdsEnd = System.nanoTime();
				
					// 2단계: 선별된 ID로만 Post + writer + category 페치 조인
					long tFetchStart = System.nanoTime();
					List<Post> fetchedPosts = pageIds.isEmpty()
						? List.of()
						: postRepository.findAllWithWriterAndCategoryByIdIn(pageIds);
					long tFetchEnd = System.nanoTime();
				
					// IN 절은 순서를 보장하지 않으므로 pageIds 순서대로 복원
					java.util.Map<Long, Post> postById = fetchedPosts.stream()
						.collect(java.util.stream.Collectors.toMap(
						Post::getId,
						java.util.function.Function.identity(),
						(a, b) -> a,
						java.util.LinkedHashMap::new
					));
					
					List<Post> orderedPosts = pageIds.stream()
						.map(postById::get)
						.filter(java.util.Objects::nonNull)
						.toList();
				
					// 3단계: 카운트 분리 측정
					long tCountStart = System.nanoTime();
					long totalElements = (pageIds.isEmpty() && offset == 0) ? 0L : getCachedTagCount(tagId, normalizedCategory);
					long tCountEnd = System.nanoTime();
				
					long idsMs = (tIdsEnd - tIdsStart) / 1_000_000;
					long fetchMs = (tFetchEnd - tFetchStart) / 1_000_000;
					long countMs = (tCountEnd - tCountStart) / 1_000_000;
					long repoMs = idsMs + fetchMs + countMs;
				
					long tMapStart = System.nanoTime();
					List<PostDto.FeedItem> items = orderedPosts.stream()
					.map(PostDto.FeedItem::from)
						.toList();
					long tMapEnd = System.nanoTime();
				
					long mapMs = (tMapEnd - tMapStart) / 1_000_000;
					log.info("[FEED-TAG] tagId={} category={} idsMs={} fetchMs={} countMs={} repoMs={} mapMs={} totalElements={}",
						    tagId, normalizedCategory, idsMs, fetchMs, countMs, repoMs, mapMs, totalElements);

					int totalPages = (int) Math.ceil((double)totalElements / limit);
					return new PageResponse<>(
						items,
						pageIndex + 1,
						limit,
						totalElements,
						totalPages,
						pageIndex + 1 < totalPages
					);
				} else if (normalizedCategory == null) {
					postPage = postRepository.findFeedByTagIdOnly(PostStatus.PUBLISHED, "N", tagId, pageable);
				} else {
					postPage = postRepository.searchFeedByTagId(PostStatus.PUBLISHED, "N", normalizedCategory, tagId, pageable);
				}
	        } else if (normalizedKeyword != null && !hasOtherFilter) {
	            String booleanQuery = toBooleanModeQuery(normalizedKeyword);
	            int limit = pageable.getPageSize();
	            int offset = (int) pageable.getOffset();

	            List<Post> posts = postRepository.searchFeedByFullText(
	                    PostStatus.PUBLISHED.name(),
	                    "N",
	                    booleanQuery,
	                    limit,
	                    offset
	            );
	            Long total = postRepository.countFeedByFullText(PostStatus.PUBLISHED.name(), booleanQuery);
	            postPage = new PageImpl<>(posts, pageable, total);
	        } else if (hasOtherFilter || normalizedKeyword != null) {
	        	boolean onlyCategoryFilter = 
	        		normalizedCategory != null
	        		&& normalizedUsername == null
	        		&& fromDate == null
	        		&& normalizedTag == null
	        		&& normalizedKeyword == null;
	        	postPage = onlyCategoryFilter
	        		? postRepository.findFeedByCategorySlug(PostStatus.PUBLISHED, "N", normalizedCategory, pageable)
	        		: postRepository.searchFeed(PostStatus.PUBLISHED, "N", normalizedCategory, normalizedUsername, fromDate, normalizedTag, normalizedKeyword, pageable);
	        	
	        } else {
	            postPage = postRepository.findBasicFeed(PostStatus.PUBLISHED, "N", pageable);
	        }
	        
	        long tRepo = System.nanoTime();
	        List<PostDto.FeedItem> items = postPage.getContent().stream()
	                .map(PostDto.FeedItem::from)
	                .toList();
	        long tMap = System.nanoTime();
	        log.info("[FEED] branch={} repoMs={} mapMs={} totalElements={}",branch,(tRepo - t0) / 1_000_000,(tMap - tRepo) / 1_000_000,postPage.getTotalElements());
	        return new PageResponse<>(
	                items,
	                postPage.getNumber() + 1,
	                postPage.getSize(),
	                postPage.getTotalElements(),
	                postPage.getTotalPages(),
	                postPage.hasNext()
	        );
	    }

    // GetPost
    @Transactional
    public PostDto.DetailResponse getPost(
            Long postId,
            Long loginMemberId,
            String viewerKey) {

        Post post = postRepository
                .findByIdAndStatusNot(postId, PostStatus.DELETED)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.POST_NOT_FOUND));

        boolean isAuthor = loginMemberId != null
                && post.isWrittenBy(loginMemberId);

        // 게시글 상세 조회 권한 검증
        validatePostReadAccess(post, loginMemberId);

        LocalDate today = LocalDate.now();

        // 작성자 본인을 제외하고 조회수 처리
        if (!isAuthor && viewerKey != null && !viewerKey.isBlank()) {

            boolean alreadyViewed = postViewRepository
                    .existsByPostAndViewerKeyAndViewDate(
                            post, viewerKey, today);

            if (!alreadyViewed) {
                postRepository.incrementViewCnt(post.getId());

                Member viewer = loginMemberId != null
                        ? memberRepository.findById(loginMemberId)
                                .orElse(null)
                        : null;

                PostView postView = PostView.builder()
                        .post(post)
                        .member(viewer)
                        .viewerKey(viewerKey)
                        .viewDate(today)
                        .build();

                postViewRepository.save(postView);
            }
        }

        // 조회수 변경 후 게시글 재조회
        Post refreshed = postRepository
                .findByIdAndStatusNot(postId, PostStatus.DELETED)
                .orElseThrow(() ->
                        new BusinessException(ErrorCode.POST_NOT_FOUND));

        // 재조회한 게시글의 접근 권한 확인
        validatePostReadAccess(refreshed, loginMemberId);

        List<String> tags = getTagNamesByPostId(refreshed.getId());

        // 비로그인 사용자의 북마크와 좋아요 여부는 조회하지 않고 false로 반환한다.
        boolean bookmarked = false;
        boolean liked = false;

        if (loginMemberId != null) {
            bookmarked = bookmarkRepository.existsByPost_IdAndMember_Id(postId, loginMemberId);
            liked = postLikeRepository.existsByPost_IdAndMember_Id(postId, loginMemberId);
        }

        return PostDto.DetailResponse.from(refreshed, tags, bookmarked, liked);
    }

    // CreatePost
    @Transactional
    public PostDto.CreateResponse createPost(Long loginMemberId, PostDto.CreateRequest request) {
        Member writer = memberRepository.findById(loginMemberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        Category category = findActiveCategoryIfPresent(request.categoryId());
        String summary = resolveSummary(request.summary(), request.content());

        Post post = Post.builder()
                .writer(writer)
                .category(category)
                .title(request.title())
                .content(request.content())
                .summary(summary)
                .thumbnailUrl(request.thumbnailUrl())
                .status(request.status())
                .build();

        Post saved = postRepository.save(post);
        syncPostTags(saved, request.tags());
        clearTagCaches(); // 오래된 카운터 보이지 않게 하기
        return PostDto.CreateResponse.from(saved);
    }

    // UpdatePost
    @Transactional
    public PostDto.IdResponse updatePost(Long loginMemberId, Long postId, PostDto.UpdateRequest request) {
        Post post = postRepository.findByIdAndStatusNot(postId, PostStatus.DELETED)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));

        validateOwner(loginMemberId, post);
        Category category = resolveCategoryForUpdate(post.getCategory(), request.categoryId());
        String summary = resolveSummary(request.summary(), request.content());

        post.update(
                category,
                request.title(),
                request.content(),
                summary,
                request.thumbnailUrl()
        );
        syncPostTags(post, request.tags());
        clearTagCaches(); // 오래된 카운터 보이지 않게 하기
        return new PostDto.IdResponse(post.getId());
    }

    // ChangeStatus
    @Transactional
    public PostDto.StatusResponse changeStatus(Long loginMemberId, Long postId, PostDto.StatusChangeRequest request) {
        Post post = postRepository.findByIdAndStatusNot(postId, PostStatus.DELETED)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));

        validateOwner(loginMemberId, post);
        post.changeStatus(request.status());
        clearTagCaches(); // 오래된 카운터 보이지 않게 하기
        return PostDto.StatusResponse.from(post);
    }

    // DeletePost
    @Transactional
    public Void deletePost(Long loginMemberId, Long postId) {
        Post post = postRepository.findByIdAndStatusNot(postId, PostStatus.DELETED)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));

        validateOwner(loginMemberId, post);
        post.softDelete();
        clearTagCaches(); // 오래된 카운터 보이지 않게 하기
        return null;
    }

    // 피드 정렬 헬퍼 함수 1
    private String normalizeSearchKeyword(String keyword) {
        if (keyword == null) {
            return null;
        }
        String trimmed = keyword.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    // 피드 정렬 헬퍼 함수 2
    private String toBooleanModeQuery(String keyword) {
        String cleaned = keyword.replaceAll("[+\\-*~<>()\"@]", " ").trim().replaceAll("\\s+", " ");
        return cleaned.isEmpty() ? keyword : cleaned;
    }

    // 새 글 작성용: 카테고리 지정 시 존재 + 사용중(Y) 검증
    private Category findActiveCategoryIfPresent(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CATEGORY_NOT_AVAILABLE));

        validateCategoryActive(category);
        return category;
    }

    // 글 수정용: 기존 카테고리와 같으면 허용, 변경했으면 사용중(Y) 검증
    private Category resolveCategoryForUpdate(Category currentCategory, Long requestedCategoryId) {
        if (requestedCategoryId == null) {
            return currentCategory;
        }

        Long currentCategoryId = currentCategory != null ? currentCategory.getId() : null;
        Category category = categoryRepository.findById(requestedCategoryId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CATEGORY_NOT_AVAILABLE));

        if (!requestedCategoryId.equals(currentCategoryId)) {
            validateCategoryActive(category);
        }
        return category;
    }

    // isUsed != true 시 동작
    private void validateCategoryActive(Category category) {
        if (!category.isUsed()) {
            throw new BusinessException(ErrorCode.CATEGORY_NOT_AVAILABLE);
        }
    }

    // ValidateOwner
    private void validateOwner(Long loginMemberId, Post post) {
        if (loginMemberId == null || !post.isWrittenBy(loginMemberId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
    }

    /**
     * [API-102] 게시글 상세 조회 권한 검증
     * - 삭제된 게시글은 모든 사용자 접근 불가
     * - 작성자 본인은 삭제되지 않은 자신의 글 조회 가능
     * - 비공개 및 임시저장 게시글은 타인 접근 불가
     * - 관리자 숨김 처리된 발행 게시글은 관리자 조회 가능
     * - 접근 불가 시 게시글 존재 여부를 노출하지 않도록 404 반환
     */
    private void validatePostReadAccess(Post post, Long loginMemberId) {

        // 1. 삭제된 게시글 접근 차단
        if (post.isDeleted()) {
            throw new BusinessException(ErrorCode.POST_NOT_FOUND);
        }

        // 2. 작성자 본인은 접근 허용
        if (loginMemberId != null && post.isWrittenBy(loginMemberId)) {
            return;
        }

        // 3. 발행 상태가 아닌 게시글은 타인 접근 차단
        if (post.getStatus() != PostStatus.PUBLISHED) {
            throw new BusinessException(ErrorCode.POST_NOT_FOUND);
        }

        // 4. 관리자 숨김 게시글은 관리자만 추가 접근 허용
        if (post.isHidden()) {

            boolean isAdmin = loginMemberId != null
                    && memberRepository.findById(loginMemberId)
                            .map(member -> member.getRole() != null
                                    && "ADMIN".equals(
                                            member.getRole().name()))
                            .orElse(false);

            if (!isAdmin) {
                throw new BusinessException(ErrorCode.POST_NOT_FOUND);
            }
        }
    }

    // ValidateAdmin
    private Member validateAdmin(Long loginMemberId) {
        if (loginMemberId == null) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        Member member = memberRepository.findById(loginMemberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        String roleName = member.getRole() != null ? member.getRole().toString().toUpperCase() : "";
        if (!roleName.contains("ADMIN")) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }
        return member;
    }

    // ToggleHidePost
    @Transactional
    public PostDto.StatusResponse toggleHidePost(Long loginMemberId, Long postId) {
        Member admin = validateAdmin(loginMemberId);
        Post post = postRepository.findByIdAndStatusNot(postId, PostStatus.DELETED)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));
        if (post.isHidden()) {
            post.unhide();
        } else {
            post.hide();
        }
        clearTagCaches(); // 오래된 카운터 보이지 않게 하기
        return PostDto.StatusResponse.from(post);
    }

    /** [API-416] 관리자 글 목록 - 작성일 최신순, 삭제된 글 제외, 숨김 글 포함 */
    public PageResponse<AdminDto.ContentsPostItem> getPostsForAdmin(String keyword, int page, int size) {
        String kw = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        Pageable pageable = PageRequest.of(
                Math.max(page, 1) - 1,                    // 화면은 1부터, JPA는 0부터
                Math.min(Math.max(size, 1), 50),          // 최대 50개
                Sort.by(Sort.Direction.DESC, "createdAt", "id"));

        Page<Post> result = postRepository.searchForAdmin(PostStatus.DELETED, kw, pageable);
        return PageResponse.from(result.map(AdminDto.ContentsPostItem::from));
    }

    /** [API-411] 관리자 글 숨김·해제 (권한은 SecurityConfig의 /api/admin/** 에서 확인) */
    @Transactional
    public void changeHidden(Long postId, boolean hidden) {
        Post post = postRepository.findByIdAndStatusNot(postId, PostStatus.DELETED)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));

        if (hidden) {
            post.hide();
        } else {
            post.unhide();
        }
        clearTagCaches(); // 오래된 카운터 보이지 않게 하기
    }

    private static final int MAX_SUMMARY_LENGTH = 100;

    // ResolveSummary
    private String resolveSummary(String summary, String content) {
        if (summary != null && !summary.isBlank()) {
            return formatSummaryText(summary, MAX_SUMMARY_LENGTH);
        }

        if (content == null || content.isBlank()) {
            return null;
        }

        String plain = content
                .replaceAll("```[\\s\\S]*?```", " ")
                .replaceAll("`([^`]+)`", "$1")
                .replaceAll("(?m)^#{1,6}\\s*", "")
                .replaceAll("[>*_~\\-]+", " ")
                .replaceAll("\\s+", " ")
                .trim();

        if (plain.isEmpty()) {
            return null;
        }

        return formatSummaryText(plain, MAX_SUMMARY_LENGTH);
    }

    // FormatSummaryText summary 글자 수 제한
    private String formatSummaryText(String text, int maxLen) {
        String normalized = text.replaceAll("\\s+", " ").trim();
        if (normalized.length() <= maxLen) {
            return normalized;
        }

        int cutLimit = Math.max(1, maxLen - 3); // "..." 길이를 고려해 최대 100자 안쪽으로 맞춤
        String slice = normalized.substring(0, cutLimit);
        int lastSpace = slice.lastIndexOf(' ');

        if (lastSpace >= cutLimit / 2) {
            slice = slice.substring(0, lastSpace);
        }

        return slice.trim() + "...";
    }

    // NormalizeTagName
    private String normalizeTagName(String raw) {
        if (raw == null) return "";
        String cleaned = raw.replaceFirst("^#+", "").toLowerCase().replaceAll("\\s+", "").trim();
        if (cleaned.isEmpty()) return "";
        return cleaned.length() > 20 ? cleaned.substring(0, 20) : cleaned;
    }

    // NormalizeTags (태그 최대 10개 제한, 정규화)
    private List<String> normalizeTags(List<String> rawTags) {
        if (rawTags == null || rawTags.isEmpty()) {
            return List.of();
        }

        return rawTags.stream()
                .map(this::normalizeTagName)
                .filter(t -> !t.isEmpty())
                .distinct()
                .limit(10)
                .toList();
    }

    // SyncPostTags
    private void syncPostTags(Post post, List<String> rawTags) {

        List<String> targetNames = normalizeTags(rawTags);
        java.util.Set<String> targetSet = new java.util.LinkedHashSet<>(targetNames);

        List<PostTag> existingPostTags = postTagRepository.findAllByPostId(post.getId());
        java.util.Set<String> keptTagNames = new java.util.HashSet<>();

        for (PostTag pt : existingPostTags) {
            String existingName = normalizeTagName(pt.getTag().getName());
            if (targetSet.contains(existingName)) {
                keptTagNames.add(existingName);
            } else {
                postTagRepository.delete(pt);
            }
        }

        List<String> toAddNames = targetNames.stream().filter(name -> !keptTagNames.contains(name)).toList();
        if (toAddNames.isEmpty()) {
            return;
        }

        java.util.Map<String, Tag> existingTagMap = new java.util.HashMap<>();
        for (Tag t : tagRepository.findAllByNameIn(toAddNames)) {
            existingTagMap.put(normalizeTagName(t.getName()), t);
        }

        for (String tagName : toAddNames) {
            Tag tag = existingTagMap.get(tagName);
            if (tag == null) {
                tag = tagRepository.save(Tag.builder().name(tagName).build());
            }
            postTagRepository.save(PostTag.builder().post(post).tag(tag).build());
        }
    }

    // GetTagNamesByPostId
    private List<String> getTagNamesByPostId(Long postId) {
        return postTagRepository.findAllByPostId(postId).stream().map(pt -> pt.getTag().getName()).toList();
    }
}