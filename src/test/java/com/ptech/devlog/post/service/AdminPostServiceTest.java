package com.ptech.devlog.post.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.ptech.devlog.admin.dto.AdminDto;
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.global.response.PageResponse;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.post.Repository.PostRepository;
import com.ptech.devlog.post.entity.Post;
import com.ptech.devlog.post.entity.PostStatus;

/**
 * PostService 단위 테스트 - 관리자 콘텐츠 관리 (API-411, 416)
 * - Spring 없이 실행 (MockitoExtension)
 * - PostRepository는 가짜(Mock)로 대체 → DB 없이 서비스 로직만 검증
 * - 작성자 신청 처리(API-404, 405)는 AdminWriterApplicationServiceTest 참고
 */
@ExtendWith(MockitoExtension.class)
public class AdminPostServiceTest {
	
	@Mock
	PostRepository postRepository; // 가짜 Repository
	
	@InjectMocks
	PostService postService; // 가짜 Repository가 주입된 진짜 Service
	
	// ===================================================
    // [API-411] 글 숨김·해제 - changeHidden
    // ===================================================
	
	@Test
	@DisplayName("[API-411] hidden true로 요청하면 글이 숨김 처리된다")
	void changeHidden_true_postHidden() {
		// given
		Post post = createPost(1L, "user1");
		given(postRepository.findByIdAndStatusNot(1L, PostStatus.DELETED)).willReturn(Optional.of(post));
		
		// when
		postService.changeHidden(1L, true);
		
		// then
		assertThat(post.isHidden()).isTrue();
		
	}
	
	@Test
	@DisplayName("[API-411] hidden false로 요청하면 글 숨김이 해제된다")
	void changeHidden_false_postUnhidden() {
		// given
		Post post = createPost(1L, "user1");
		post.hide();
		given(postRepository.findByIdAndStatusNot(1L, PostStatus.DELETED)).willReturn(Optional.of(post));
		
		// when
		postService.changeHidden(1L, false);
		
		// then
		assertThat(post.isHidden()).isFalse();
		
	}
	
	@Test
	@DisplayName("[API-411] 존재하지 않는 글이면 404 POST_NOT_FOUND 예외가 발생한다")
	void changeHidden_postNotFound_throwsNotFound() {
		// given
		given(postRepository.findByIdAndStatusNot(999L, PostStatus.DELETED)).willReturn(Optional.empty());
		
		// when & then
		assertBusinessException(
				() -> postService.changeHidden(999L, false),
				ErrorCode.POST_NOT_FOUND);
		
	}
	
	// ===================================================
    // [API-416] 관리자 글 목록 조회 - getPosts
    // ===================================================
	
	@Test
	@DisplayName("[API-416] 조회 결과를 ContentsPostItem으로 변환하고, 페이지 번호는 1부터 내려준다")
	void getPostsForAdmin_found_returnsPageResponse() {
		// given
		Page<Post> page = new PageImpl<>(
				List.of(createPost(1L, "user1"), createPost(2L, "user2")),
				PageRequest.of(0, 10),
				2);
		given(postRepository.searchForAdmin(any(), any(), any(Pageable.class)))
				.willReturn(page);
		
		// when
		PageResponse<AdminDto.ContentsPostItem> result =
				postService.getPostsForAdmin(null, 1, 10);
		
		// then
		assertThat(result.content())
				.extracting(AdminDto.ContentsPostItem::writerUsername)
				.containsExactly("user1", "user2");
		assertThat(result.page()).isEqualTo(1);
		assertThat(result.totalElements()).isEqualTo(2);
		assertThat(result.hasNext()).isFalse();
				
	}
	
	@Test
	@DisplayName("[API-416] 화면의 1페이지를 JPA의 0페이지로 바꾸고, 작성일 최신순으로 정렬한다")
	void getPostsForAdmin_page1_convertsToPage0AndSortsByCreatedAtDesc() {
		// given
		givenEmptyResult();
		
		// when
		postService.getPostsForAdmin(null, 1, 10);
		
		// then
		Pageable pageable = capturePageable();
		assertThat(pageable.getPageNumber()).isZero();
		assertThat(pageable.getPageSize()).isEqualTo(10);
        assertThat(pageable.getSort().getOrderFor("createdAt").getDirection())
                .isEqualTo(Sort.Direction.DESC);
		
	}
	
	@Test
    @DisplayName("[API-416] 페이지 번호가 0 이하면 첫 페이지로 조회한다")
	void getPostsForAdmin_pageZeroOrNegative_firstPage() {
		// given
        givenEmptyResult();
        
        // when
 		postService.getPostsForAdmin(null, -3, 10);
 		
 		// then
        assertThat(capturePageable().getPageNumber()).isZero();
	}
	
	@Test
    @DisplayName("[API-416] 한 페이지 크기가 50을 넘으면 50으로 제한한다")
	void getPostsForAdmin_sizeOver50_limitedTo50() {
		// given
        givenEmptyResult();
        
        // when
 		postService.getPostsForAdmin(null, 1, 1000);
 		
 		// then
        assertThat(capturePageable().getPageSize()).isEqualTo(50);
	}
	
	@Test
    @DisplayName("[API-416] 한 페이지 크기가 0 이하면 1로 조회한다")
	void getPostsForAdmin_sizeZeroOrNegative_atLeast1() {
		// given
        givenEmptyResult();
        
        // when
  		postService.getPostsForAdmin(null, 1, 0);
  		
  		// then
        assertThat(capturePageable().getPageSize()).isEqualTo(1);
	}
	
	@Test
    @DisplayName("[API-416] 한 페이지 크기가 정확히 50이면 50으로 조회한다 (경계값)")
	void getPostsForAdmin_size50_keeps50() {
		// given
        givenEmptyResult();
        
        // when
  		postService.getPostsForAdmin(null, 1, 50);
  		
  		// then
        assertThat(capturePageable().getPageSize()).isEqualTo(50);
	}
	
	@Test
    @DisplayName("[API-416] 한 페이지 크기가 51이면 50으로 제한한다 (경계값)")
	void getPostsForAdmin_size51_limitedTo50() {
		// given
        givenEmptyResult();
        
        // when
  		postService.getPostsForAdmin(null, 1, 51);
  		
  		// then
        assertThat(capturePageable().getPageSize()).isEqualTo(50);
	}
	
	@Test
    @DisplayName("[API-416] 검색어가 공백뿐이면 검색 조건 없이(null) 조회한다")
	void getPostsForAdmin_blankKeyword_searchesWitNull() {
		// given
        givenEmptyResult();
        
        // when
  		postService.getPostsForAdmin("  ", 1, 51);
  		
  		//then
  		then(postRepository).should()
  				.searchForAdmin(eq(PostStatus.DELETED), isNull(), any(Pageable.class));
	}
	
	@Test
    @DisplayName("[API-416] 응답 필드 7개가 글 정보와 같다")
	void getPostsForAdmin_found_mapsAllFields() {
		// given
		LocalDateTime createdAt = LocalDateTime.of(2026, 12, 1, 9, 0);
		
		Post post = createPost(1L, "user1");
		ReflectionTestUtils.setField(post, "createdAt", createdAt);
		
		given(postRepository.searchForAdmin(any(), any(), any(Pageable.class)))
				.willReturn(new PageImpl<>(List.of(post), PageRequest.of(0, 10), 1));
		
		// when
		AdminDto.ContentsPostItem item = 
				postService.getPostsForAdmin(null, 1, 10).content().get(0);
		
		// then
		assertThat(item.postId()).isEqualTo(1L);
		assertThat(item.title()).isEqualTo("TEST");
		assertThat(item.writerUsername()).isEqualTo("user1");
		assertThat(item.writerNickname()).isEqualTo("user1닉네임");
		assertThat(item.status()).isEqualTo(PostStatus.DRAFT);
		assertThat(item.hidden()).isEqualTo(false);
		assertThat(item.createdAt()).isEqualTo(createdAt);
	}
	
	// ===================================================
    // 테스트 도우미 메서드
    // ===================================================
	
	/** 테스트용 회원 생성 (DB 저장을 안 하니 id는 직접 넣어줌) */
    private Member createMember(Long id, String username) {
        Member member = Member.builder()
                .email(username + "@test.com")
                .password("encoded-password")
                .username(username)
                .nickname(username + "닉네임")
                .build();
        ReflectionTestUtils.setField(member, "id", id);
        return member;
    }
	
	/** 테스트용 게시글 생성 (DB 저장을 안 하니 id는 직접 넣어줌) */
	private Post createPost(Long id, String username) {
		Post post = Post.builder()
				.writer(createMember(id, username))
                .title("TEST")
                .content("해당 게시물은 테스트 게시물 입니다.")
                .summary("요약")
                .thumbnailUrl("썸네일")
                .build();
		ReflectionTestUtils.setField(post, "id", id);
		return post;
	}
	
	/** 예외 종류(BusinessException)와 ErrorCode까지 확인 */
    private void assertBusinessException(ThrowingCallable action, ErrorCode expected) {
        assertThatThrownBy(action)
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(expected);
    }
    
    /** Repository가 빈 결과를 돌려주도록 설정 */
    private void givenEmptyResult() {
    	given(postRepository.searchForAdmin(any(), any(), any(Pageable.class)))
    			.willReturn(Page.empty(PageRequest.of(0, 10)));
    }
    
    /** Service가 Repository에 넘긴 Pageable을 꺼내 옴 */
    private Pageable capturePageable() {
    	ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
    	then(postRepository).should()
    			.searchForAdmin(any(), any(), captor.capture());
    	return captor.getValue();
    }
	
}
