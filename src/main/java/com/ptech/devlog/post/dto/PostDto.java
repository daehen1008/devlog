//package com.ptech.devlog.post.dto;
//
//import java.time.LocalDateTime;
//import java.util.List;
//
//import com.ptech.devlog.category.dto.CategoryDto;
//import com.ptech.devlog.member.dto.WriterResponse;
//import com.ptech.devlog.post.entity.PostStatus;
//
//import jakarta.validation.constraints.NotBlank;
//import jakarta.validation.constraints.NotNull;
//import jakarta.validation.constraints.Size;
//
///** 게시글 API DTO (API-101 ~ 106, 111) */
//public class PostDto {
//
//    private PostDto() {
//    }
//
//    /** [API-101] 피드 목록 항목 (블로그 글 목록, 같은 카테고리의 글 등에서도 같은 형태 사용) */
//    public record FeedItem(
//            Long postId,
//            String title,
//            String summary,
//            String thumbnailUrl,
//            WriterResponse writer,
//            CategoryDto.CategoryInfo category,
//            List<String> tags,
//            int likeCount,
//            int commentCount,
//            int viewCount,
//            LocalDateTime publishedAt) {
//    }
//
//    /** [API-102] 글 상세 응답 */
//    public record DetailResponse(
//            Long postId,
//            String title,
//            String content,
//            String summary,
//            String thumbnailUrl,
//            PostStatus status,
//            boolean hidden,
//            DetailWriter writer,
//            CategoryDto.CategoryInfo category,
//            List<String> tags,
//            int likeCount,
//            int commentCount,
//            int viewCount,
//            boolean liked,
//            boolean bookmarked,
//            boolean isOwner,
//            LocalDateTime publishedAt,
//            LocalDateTime updatedAt) {
//    }
//
//    /** 글 상세의 작성자 정보 (소개글 bio 포함) */
//    public record DetailWriter(String username, String nickname, String profileImageUrl, String bio) {
//    }
//
//    /** [API-103] 글 작성 요청 (content, categoryId는 발행할 때만 필수 → 서비스에서 검사) */
//    public record CreateRequest(
//            @NotBlank(message = "제목은 필수입니다.")
//            @Size(max = 100, message = "제목은 100자 이하입니다.")
//            String title,
//
//            String content,
//
//            @Size(max = 150, message = "요약은 150자 이하입니다.")
//            String summary,
//
//            Long categoryId,
//
//            @Size(max = 10, message = "태그는 최대 10개입니다.")
//            List<@Size(max = 20, message = "태그는 20자 이하입니다.") String> tags,
//
//            String thumbnailUrl,
//
//            @NotNull(message = "상태는 필수입니다. (DRAFT / PUBLISHED)")
//            PostStatus status) {
//    }
//
//    /** [API-104] 글 수정 요청 (상태는 API-105로만 변경) */
//    public record UpdateRequest(
//            @NotBlank(message = "제목은 필수입니다.")
//            @Size(max = 100, message = "제목은 100자 이하입니다.")
//            String title,
//
//            String content,
//
//            @Size(max = 150, message = "요약은 150자 이하입니다.")
//            String summary,
//
//            Long categoryId,
//
//            @Size(max = 10, message = "태그는 최대 10개입니다.")
//            List<@Size(max = 20, message = "태그는 20자 이하입니다.") String> tags,
//
//            String thumbnailUrl) {
//    }
//
//    /** [API-103] 글 작성 응답 */
//    public record CreateResponse(Long postId, PostStatus status) {
//    }
//
//    /** [API-104] 글 수정 응답 */
//    public record IdResponse(Long postId) {
//    }
//
//    /** [API-105] 글 상태 변경 요청 */
//    public record StatusChangeRequest(@NotNull(message = "상태는 필수입니다.") PostStatus status) {
//    }
//
//    /** [API-105] 글 상태 변경 응답 */
//    public record StatusResponse(Long postId, PostStatus status) {
//    }
//}

package com.ptech.devlog.post.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.ptech.devlog.post.entity.Post;
import com.ptech.devlog.post.entity.PostStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;

public class PostDto {
	private PostDto() { }
	
	@Schema(name = "PostFeedItem", description = "[API-101] 피드 목록 항목")
	public record FeedItem(
		Long id,
		String title,
		String summary,
		String thumbnailUrl,
		Long writerId,
		String writerUsername,
		String writerNickname,
		Long categoryId,
		String categorySlug,
		Integer viewCnt,
		Integer likeCnt,
		Integer commentCnt,
		LocalDateTime publishedAt) {
		public static FeedItem from(Post post) {
			return new FeedItem(
				post.getId(),
				post.getTitle(),
				post.getSummary(),
				post.getThumbnailUrl(),
				post.getWriter() != null ? post.getWriter().getId() : null,
				post.getWriter() != null ? post.getWriter().getUsername() : null,
						post.getWriter() != null
					    ? (post.getWriter().isWithdrawn()
					        ? "탈퇴한 사용자"
					        : post.getWriter().getNickname())
					    : null,
				post.getCategory() != null ? post.getCategory().getId() : null,
				post.getCategory() != null ? post.getCategory().getSlug() : null,
				post.getViewCnt(),
				post.getLikeCnt(),
				post.getCommentCnt(),
				post.getPublishedAt());
		}
	}

	@Schema(name = "PostDetailResponse", description = "[API-102] 글 상세 응답")
	public record DetailResponse(
		Long id,
		String title,
		String content,
		String summary,
		String thumbnailUrl,
		String hiddenYn,
		PostStatus status,
		Long writerId,
		String writerUsername,
		String writerNickname,
		Long categoryId,
		String categoryName,
		List<String> tags,
		Integer viewCnt,
		Integer likeCnt,
		Integer commentCnt,
		boolean bookmarked,
		boolean liked,
		LocalDateTime publishedAt,
		LocalDateTime createdAt,
		LocalDateTime updatedAt) {

		public static DetailResponse from(Post post, List<String> tags, boolean bookmarked, boolean liked) {
			List<String> safeTags = tags == null ? List.of() : List.copyOf(tags);
			return new DetailResponse(
				post.getId(),
				post.getTitle(),
				post.getContent(),
				post.getSummary(),
				post.getThumbnailUrl(),
				post.getHiddenYn(),
				post.getStatus(),
				post.getWriter() != null ? post.getWriter().getId() : null,
				post.getWriter() != null ? post.getWriter().getUsername() : null,
				post.getWriter() != null
					? (post.getWriter().isWithdrawn()
						? "탈퇴한 사용자"
						: post.getWriter().getNickname())
					: null,
				post.getCategory() != null ? post.getCategory().getId() : null,
				post.getCategory() != null ? post.getCategory().getName() : null,
				safeTags,
				post.getViewCnt(),
				post.getLikeCnt(),
				post.getCommentCnt(),
				bookmarked,
				liked,
				post.getPublishedAt(),
				post.getCreatedAt(),
				post.getUpdatedAt());
		}

		public static DetailResponse from(Post post) {
			return from(post, List.of(), false, false);
		}
	}
	
	@Schema(name = "PostCreateRequest", description = "[API-103] 글 작성 요청")
	public record CreateRequest(
		Long categoryId,
		@NotBlank @Size(max = 100) String title,
		String content,
		@Size(max = 150) String summary,
		@Size(max = 500) String thumbnailUrl,
		@Size(max = 10) List<@Size(max = 20) String> tags,
		@NotNull PostStatus status) {
		
	}
	
	@Schema(name = "PostCreateResponse", description = "[API-103] 글 작성 응답")
	public record CreateResponse(
		Long id,
		PostStatus status,
		LocalDateTime publishedAt){

		public static CreateResponse from(Post post) {
			return new CreateResponse(post.getId(),post.getStatus(),post.getPublishedAt());
		}
	}
	
	@Schema(name = "PostUpdateRequest", description = "[API-104] 글 수정 요청")
	public record UpdateRequest(
			Long categoryId,
			@NotBlank @Size(max = 100) String title,
			String content,
			@Size(max = 150) String summary,
			@Size(max = 500) String thumbnailUrl,
			@Size(max = 10) List<@Size(max = 20) String> tags){
		
	}
	
	@Schema(name = "PostIdResponse", description = "[API-104] 글 수정 응답")
	public record IdResponse(
		Long id) {
		
	}
	
	@Schema(name = "PostStatusChangeRequest", description = "[API-105] 글 상태 변경 요청")
	public record StatusChangeRequest(
		@NotNull PostStatus status) {
		
	}
	
	@Schema(name = "PostStatusResponse", description = "[API-105] 글 상태 변경 응답")
	public record StatusResponse(
		Long id,
		PostStatus status,
		LocalDateTime publishedAt,
		LocalDateTime updatedAt
	) {
		public static StatusResponse from(Post post) {
			return new StatusResponse(post.getId(), post.getStatus(), post.getPublishedAt(), post.getUpdatedAt());
		}
	}
}