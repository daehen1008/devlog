package com.ptech.devlog.post.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import com.ptech.devlog.bookmark.repository.BookmarkRepository;
import com.ptech.devlog.category.entity.Category;
import com.ptech.devlog.category.repository.CategoryRepository;
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.global.response.PageResponse;
import com.ptech.devlog.like.repository.PostLikeRepository;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberRole;
import com.ptech.devlog.member.repository.MemberRepository;
import com.ptech.devlog.post.Repository.PostRepository;
import com.ptech.devlog.post.Repository.PostViewRepository;
import com.ptech.devlog.post.dto.PostDto;
import com.ptech.devlog.post.entity.Post;
import com.ptech.devlog.post.entity.PostStatus;
import com.ptech.devlog.post.entity.PostView;
import com.ptech.devlog.tag.entity.PostTag;
import com.ptech.devlog.tag.entity.Tag;
import com.ptech.devlog.tag.repository.PostTagRepository;
import com.ptech.devlog.tag.repository.TagRepository;

/**
 * PostService 단위 테스트 - 피드·상세·작성·수정·상태 변경·삭제 (API-101 ~ 106)
 * - Spring 없이 실행 (MockitoExtension), Repository는 모두 가짜(Mock)
 * - 관리자 숨김·관리자 글 목록(API-411, 416)은 AdminPostServiceTest 참고
 */
@ExtendWith(MockitoExtension.class)
class PostServiceTest {

    private static final Long WRITER_ID = 1L;
    private static final Long OTHER_ID = 2L;
    private static final Long POST_ID = 100L;
    private static final Long CATEGORY_ID = 10L;

    @Mock PostRepository postRepository;
    @Mock PostViewRepository postViewRepository;
    @Mock MemberRepository memberRepository;
    @Mock CategoryRepository categoryRepository;
    @Mock PostTagRepository postTagRepository;
    @Mock TagRepository tagRepository;
    @Mock BookmarkRepository bookmarkRepository;
    @Mock PostLikeRepository postLikeRepository;

    @InjectMocks
    PostService postService;

    // ===================================================
    // [API-101] 피드
    // ===================================================
    @Nested
    @DisplayName("[API-101] 피드")
    class GetFeed {

        @Test
        @DisplayName("최신순이면 발행일·ID 내림차순으로, 화면 1페이지를 JPA 0페이지로 조회한다")
        void latest_sortByPublishedAt() {
            givenFeedResult(List.of(), 0);

            postService.getFeed("latest", "week", null, null, null, null, 1, 10);

            Pageable pageable = captureFeedPageable();
            assertThat(pageable.getPageNumber()).isZero();
            assertThat(pageable.getPageSize()).isEqualTo(10);
            assertThat(pageable.getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "publishedAt", "id"));
        }

        @Test
        @DisplayName("인기순이면 조회수·ID 내림차순으로 조회한다")
        void popular_sortByViewCnt() {
            givenFeedResult(List.of(), 0);

            postService.getFeed("popular", "all", null, null, null, null, 1, 10);

            assertThat(captureFeedPageable().getSort())
                    .isEqualTo(Sort.by(Sort.Direction.DESC, "viewCnt", "id"));
        }

        @Test
        @DisplayName("인기순 + 1주이면 7일 전부터의 글만, 전체 기간이면 기간 조건 없이 조회한다")
        void popular_periodFilter() {
            givenFeedResult(List.of(), 0);
            LocalDateTime before = LocalDateTime.now().minusDays(7);

            postService.getFeed("popular", "week", null, null, null, null, 1, 10);
            postService.getFeed("popular", "all", null, null, null, null, 1, 10);

            ArgumentCaptor<LocalDateTime> captor = ArgumentCaptor.forClass(LocalDateTime.class);
            then(postRepository).should(times(2)).searchFeed(
                    any(), any(), any(), any(), captor.capture(), any(), any(), any(Pageable.class));
            List<LocalDateTime> fromDates = captor.getAllValues();

            assertThat(fromDates.get(0)).isAfterOrEqualTo(before).isBefore(LocalDateTime.now().minusDays(6));
            assertThat(fromDates.get(1)).isNull();
        }

        @Test
        @DisplayName("최신순이면 기간(period)을 보내도 기간 조건 없이 조회한다")
        void latest_ignoresPeriod() {
            givenFeedResult(List.of(), 0);

            postService.getFeed("latest", "week", null, null, null, null, 1, 10);

            then(postRepository).should().searchFeed(
                    any(), any(), any(), any(), isNull(), any(), any(), any(Pageable.class));
        }

        @Test
        @DisplayName("발행·공개 글만 조회하고, 태그의 #·대문자와 검색어·카테고리의 앞뒤 공백을 정리한다")
        void normalizesConditions() {
            givenFeedResult(List.of(), 0);

            postService.getFeed("latest", "week", " backend ", "#Spring", " 동시성 ", " ", 1, 10);

            then(postRepository).should().searchFeed(
                    eq(PostStatus.PUBLISHED), eq("N"), eq("backend"), isNull(),
                    isNull(), eq("spring"), eq("동시성"), any(Pageable.class));
        }

        @Test
        @DisplayName("조회 결과를 FeedItem으로 바꾸고 페이지 번호는 1부터 내려준다")
        void mapsToFeedItem() {
            Post post = publishedPost(POST_ID, writer(WRITER_ID, "writer1"), category(CATEGORY_ID, "backend", "Y"));
            givenFeedResult(List.of(post), 1);

            PageResponse<PostDto.FeedItem> result =
                    postService.getFeed("latest", "week", null, null, null, null, 1, 10);

            assertThat(result.page()).isEqualTo(1);
            assertThat(result.totalElements()).isEqualTo(1);
            PostDto.FeedItem item = result.content().get(0);
            assertThat(item.id()).isEqualTo(POST_ID);
            assertThat(item.writerUsername()).isEqualTo("writer1");
            assertThat(item.categorySlug()).isEqualTo("backend");
        }

        @Test
        @DisplayName("다음 페이지가 있으면 hasNext가 true, 마지막 페이지면 false다")
        void hasNext() {
            // 글 25개, 한 페이지 10개 → 1페이지는 다음 페이지가 있음
            given(postRepository.searchFeed(any(), any(), any(), any(), any(), any(), any(), any(Pageable.class)))
                    .willAnswer(inv -> new PageImpl<Post>(List.of(), inv.getArgument(7), 25));

            PageResponse<PostDto.FeedItem> first =
                    postService.getFeed("latest", "week", null, null, null, null, 1, 10);
            PageResponse<PostDto.FeedItem> last =
                    postService.getFeed("latest", "week", null, null, null, null, 3, 10);

            assertThat(first.hasNext()).isTrue();
            assertThat(last.hasNext()).isFalse();
        }

        private void givenFeedResult(List<Post> posts, long total) {
            given(postRepository.searchFeed(any(), any(), any(), any(), any(), any(), any(), any(Pageable.class)))
                    .willAnswer(inv -> new PageImpl<>(posts, inv.getArgument(7), total));
        }

        private Pageable captureFeedPageable() {
            ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
            then(postRepository).should().searchFeed(
                    any(), any(), any(), any(), any(), any(), any(), captor.capture());
            return captor.getValue();
        }
    }

    // ===================================================
    // [API-102] 글 상세
    // ===================================================
    @Nested
    @DisplayName("[API-102] 글 상세")
    class GetPost {

        @Test
        @DisplayName("비로그인 사용자가 처음 보면 조회 기록을 남기고 조회수를 1 올린다")
        void guest_firstView_increasesViewCnt() {
            Post post = publishedPost(POST_ID, writer(WRITER_ID, "writer1"), category(CATEGORY_ID, "backend", "Y"));
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.of(post));
            given(postViewRepository.existsByPostAndViewerKeyAndViewDate(eq(post), eq("viewer-key"), any(LocalDate.class)))
                    .willReturn(false);
            given(postTagRepository.findAllByPostId(POST_ID))
                    .willReturn(List.of(PostTag.builder().post(post).tag(Tag.builder().name("spring").build()).build()));

            PostDto.DetailResponse result = postService.getPost(POST_ID, null, "viewer-key");

            then(postViewRepository).should().save(any(PostView.class));
            then(postRepository).should().incrementViewCnt(POST_ID);
            assertThat(result.id()).isEqualTo(POST_ID);
            assertThat(result.tags()).containsExactly("spring");
        }

        @Test
        @DisplayName("오늘 이미 본 사용자면 조회수를 올리지 않는다")
        void alreadyViewed_noIncrease() {
            Post post = publishedPost(POST_ID, writer(WRITER_ID, "writer1"), category(CATEGORY_ID, "backend", "Y"));
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.of(post));
            given(postViewRepository.existsByPostAndViewerKeyAndViewDate(eq(post), eq("viewer-key"), any(LocalDate.class)))
                    .willReturn(true);

            postService.getPost(POST_ID, null, "viewer-key");

            then(postViewRepository).should(never()).save(any(PostView.class));
            then(postRepository).should(never()).incrementViewCnt(anyLong());
        }

        @Test
        @DisplayName("작성자 본인이 보면 조회수를 올리지 않는다")
        void author_noIncrease() {
            Post post = publishedPost(POST_ID, writer(WRITER_ID, "writer1"), category(CATEGORY_ID, "backend", "Y"));
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.of(post));

            postService.getPost(POST_ID, WRITER_ID, "viewer-key");

            then(postViewRepository).shouldHaveNoInteractions();
            then(postRepository).should(never()).incrementViewCnt(anyLong());
        }

        @Test
        @DisplayName("임시저장 글은 작성자는 볼 수 있다")
        void draft_byAuthor_success() {
            Post post = draftPost(POST_ID, writer(WRITER_ID, "writer1"));
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.of(post));

            PostDto.DetailResponse result = postService.getPost(POST_ID, WRITER_ID, "viewer-key");

            assertThat(result.status()).isEqualTo(PostStatus.DRAFT);
        }

        @Test
        @DisplayName("임시저장 글을 다른 사람이 보면 404 POST_NOT_FOUND")
        void draft_byOther_notFound() {
            Post post = draftPost(POST_ID, writer(WRITER_ID, "writer1"));
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.of(post));

            assertBusinessException(() -> postService.getPost(POST_ID, OTHER_ID, "viewer-key"),
                    ErrorCode.POST_NOT_FOUND);
            then(postViewRepository).shouldHaveNoInteractions();
        }

        @Test
        @DisplayName("관리자가 숨긴 글을 일반 회원이 보면 404 POST_NOT_FOUND")
        void hidden_byUser_notFound() {
            Post post = publishedPost(POST_ID, writer(WRITER_ID, "writer1"), category(CATEGORY_ID, "backend", "Y"));
            post.hide();
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.of(post));
            given(memberRepository.findById(OTHER_ID)).willReturn(Optional.of(member(OTHER_ID, "user1")));

            assertBusinessException(() -> postService.getPost(POST_ID, OTHER_ID, "viewer-key"),
                    ErrorCode.POST_NOT_FOUND);
        }

        @Test
        @DisplayName("관리자가 숨긴 글을 비로그인 사용자가 보면 404 POST_NOT_FOUND")
        void hidden_byGuest_notFound() {
            Post post = publishedPost(POST_ID, writer(WRITER_ID, "writer1"), category(CATEGORY_ID, "backend", "Y"));
            post.hide();
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.of(post));

            assertBusinessException(() -> postService.getPost(POST_ID, null, "viewer-key"),
                    ErrorCode.POST_NOT_FOUND);
        }

        @Test
        @DisplayName("관리자는 숨긴 글도 볼 수 있다")
        void hidden_byAdmin_success() {
            Post post = publishedPost(POST_ID, writer(WRITER_ID, "writer1"), category(CATEGORY_ID, "backend", "Y"));
            post.hide();
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.of(post));
            given(memberRepository.findById(OTHER_ID)).willReturn(Optional.of(admin(OTHER_ID, "admin")));
            given(postViewRepository.existsByPostAndViewerKeyAndViewDate(eq(post), eq("viewer-key"), any(LocalDate.class)))
                    .willReturn(true);

            PostDto.DetailResponse result = postService.getPost(POST_ID, OTHER_ID, "viewer-key");

            assertThat(result.hiddenYn()).isEqualTo("Y");
        }

        @Test
        @DisplayName("없거나 삭제된 글이면 404 POST_NOT_FOUND")
        void notFound() {
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.empty());

            assertBusinessException(() -> postService.getPost(POST_ID, null, "viewer-key"),
                    ErrorCode.POST_NOT_FOUND);
        }
    }

    // ===================================================
    // [API-103] 글 작성
    // ===================================================
    @Nested
    @DisplayName("[API-103] 글 작성")
    class CreatePost {

        @Test
        @DisplayName("임시저장은 카테고리 없이도 되고, 요약이 없으면 본문에서 만든다")
        void draft_withoutCategory_success() {
            given(memberRepository.findById(WRITER_ID)).willReturn(Optional.of(writer(WRITER_ID, "writer1")));
            givenSaveReturnsWithId();
            var request = new PostDto.CreateRequest(null, "제목", "## 소제목\n본문 내용", null, null, null, PostStatus.DRAFT);

            PostDto.CreateResponse result = postService.createPost(WRITER_ID, request);

            assertThat(result.id()).isEqualTo(POST_ID);
            assertThat(result.status()).isEqualTo(PostStatus.DRAFT);
            assertThat(result.publishedAt()).isNull();
            assertThat(captureSavedPost().getSummary()).isEqualTo("소제목 본문 내용");
        }

        @Test
        @DisplayName("사용 중인 카테고리로 바로 발행하면 발행일이 채워진다")
        void publish_withActiveCategory_success() {
            given(memberRepository.findById(WRITER_ID)).willReturn(Optional.of(writer(WRITER_ID, "writer1")));
            given(categoryRepository.findById(CATEGORY_ID)).willReturn(Optional.of(category(CATEGORY_ID, "backend", "Y")));
            givenSaveReturnsWithId();
            var request = new PostDto.CreateRequest(CATEGORY_ID, "제목", "본문", "요약", null, null, PostStatus.PUBLISHED);

            PostDto.CreateResponse result = postService.createPost(WRITER_ID, request);

            assertThat(result.status()).isEqualTo(PostStatus.PUBLISHED);
            assertThat(result.publishedAt()).isNotNull();
        }

        @Test
        @DisplayName("카테고리 없이 바로 발행하면 400 INVALID_INPUT")
        void publish_withoutCategory_invalidInput() {
            given(memberRepository.findById(WRITER_ID)).willReturn(Optional.of(writer(WRITER_ID, "writer1")));
            var request = new PostDto.CreateRequest(null, "제목", "본문", null, null, null, PostStatus.PUBLISHED);

            assertBusinessException(() -> postService.createPost(WRITER_ID, request), ErrorCode.INVALID_INPUT);
            then(postRepository).should(never()).save(any(Post.class));
        }

        @Test
        @DisplayName("사용 중지된 카테고리면 400 CATEGORY_NOT_AVAILABLE")
        void inactiveCategory_notAvailable() {
            given(memberRepository.findById(WRITER_ID)).willReturn(Optional.of(writer(WRITER_ID, "writer1")));
            given(categoryRepository.findById(CATEGORY_ID)).willReturn(Optional.of(category(CATEGORY_ID, "backend", "N")));
            var request = new PostDto.CreateRequest(CATEGORY_ID, "제목", "본문", null, null, null, PostStatus.DRAFT);

            assertBusinessException(() -> postService.createPost(WRITER_ID, request), ErrorCode.CATEGORY_NOT_AVAILABLE);
        }

        @Test
        @DisplayName("없는 카테고리면 400 CATEGORY_NOT_AVAILABLE")
        void unknownCategory_notAvailable() {
            given(memberRepository.findById(WRITER_ID)).willReturn(Optional.of(writer(WRITER_ID, "writer1")));
            given(categoryRepository.findById(CATEGORY_ID)).willReturn(Optional.empty());
            var request = new PostDto.CreateRequest(CATEGORY_ID, "제목", "본문", null, null, null, PostStatus.DRAFT);

            assertBusinessException(() -> postService.createPost(WRITER_ID, request), ErrorCode.CATEGORY_NOT_AVAILABLE);
        }

        @Test
        @DisplayName("작성자가 없으면 404 MEMBER_NOT_FOUND")
        void memberNotFound() {
            given(memberRepository.findById(WRITER_ID)).willReturn(Optional.empty());
            var request = new PostDto.CreateRequest(null, "제목", "본문", null, null, null, PostStatus.DRAFT);

            assertBusinessException(() -> postService.createPost(WRITER_ID, request), ErrorCode.MEMBER_NOT_FOUND);
        }

        @Test
        @DisplayName("태그는 #·대문자·공백을 정리하고 중복을 빼서, 없는 태그만 새로 만든다")
        void tags_normalizedAndSaved() {
            given(memberRepository.findById(WRITER_ID)).willReturn(Optional.of(writer(WRITER_ID, "writer1")));
            givenSaveReturnsWithId();
            given(tagRepository.findAllByNameIn(any())).willReturn(List.of(Tag.builder().name("spring").build()));
            given(tagRepository.save(any(Tag.class))).willAnswer(inv -> inv.getArgument(0));
            var request = new PostDto.CreateRequest(null, "제목", "본문", null, null,
                    List.of("#Spring", "spring", " JPA "), PostStatus.DRAFT);

            postService.createPost(WRITER_ID, request);

            ArgumentCaptor<Tag> newTag = ArgumentCaptor.forClass(Tag.class);
            then(tagRepository).should(times(1)).save(newTag.capture());
            assertThat(newTag.getValue().getName()).isEqualTo("jpa");
            then(postTagRepository).should(times(2)).save(any(PostTag.class));
        }

        private void givenSaveReturnsWithId() {
            given(postRepository.save(any(Post.class))).willAnswer(inv -> {
                Post saved = inv.getArgument(0);
                ReflectionTestUtils.setField(saved, "id", POST_ID);
                return saved;
            });
        }

        private Post captureSavedPost() {
            ArgumentCaptor<Post> captor = ArgumentCaptor.forClass(Post.class);
            then(postRepository).should().save(captor.capture());
            return captor.getValue();
        }
    }

    // ===================================================
    // [API-104] 글 수정
    // ===================================================
    @Nested
    @DisplayName("[API-104] 글 수정")
    class UpdatePost {

        @Test
        @DisplayName("작성자 본인이면 제목·본문·요약이 바뀐다")
        void owner_success() {
            Post post = publishedPost(POST_ID, writer(WRITER_ID, "writer1"), category(CATEGORY_ID, "backend", "Y"));
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.of(post));
            var request = new PostDto.UpdateRequest(null, "수정한 제목", "수정한 본문", "수정한 요약", null, null);

            PostDto.IdResponse result = postService.updatePost(WRITER_ID, POST_ID, request);

            assertThat(result.id()).isEqualTo(POST_ID);
            assertThat(post.getTitle()).isEqualTo("수정한 제목");
            assertThat(post.getContent()).isEqualTo("수정한 본문");
            assertThat(post.getSummary()).isEqualTo("수정한 요약");
            assertThat(post.getCategory().getId()).isEqualTo(CATEGORY_ID);   // categoryId를 안 보내면 그대로
        }

        @Test
        @DisplayName("작성자가 아니면 403 FORBIDDEN")
        void notOwner_forbidden() {
            Post post = publishedPost(POST_ID, writer(WRITER_ID, "writer1"), category(CATEGORY_ID, "backend", "Y"));
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.of(post));
            var request = new PostDto.UpdateRequest(null, "수정한 제목", "본문", null, null, null);

            assertBusinessException(() -> postService.updatePost(OTHER_ID, POST_ID, request), ErrorCode.FORBIDDEN);
            assertThat(post.getTitle()).isEqualTo("제목");
        }

        @Test
        @DisplayName("없거나 삭제된 글이면 404 POST_NOT_FOUND")
        void notFound() {
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.empty());
            var request = new PostDto.UpdateRequest(null, "제목", "본문", null, null, null);

            assertBusinessException(() -> postService.updatePost(WRITER_ID, POST_ID, request), ErrorCode.POST_NOT_FOUND);
        }

        @Test
        @DisplayName("사용 중지된 다른 카테고리로 바꾸면 400 CATEGORY_NOT_AVAILABLE")
        void changeToInactiveCategory_notAvailable() {
            Post post = publishedPost(POST_ID, writer(WRITER_ID, "writer1"), category(CATEGORY_ID, "backend", "Y"));
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.of(post));
            given(categoryRepository.findById(20L)).willReturn(Optional.of(category(20L, "devops", "N")));
            var request = new PostDto.UpdateRequest(20L, "제목", "본문", null, null, null);

            assertBusinessException(() -> postService.updatePost(WRITER_ID, POST_ID, request), ErrorCode.CATEGORY_NOT_AVAILABLE);
        }

        @Test
        @DisplayName("원래 카테고리가 나중에 사용 중지됐어도 같은 카테고리로 수정하는 건 된다")
        void keepInactiveCurrentCategory_success() {
            Category current = category(CATEGORY_ID, "backend", "Y");
            Post post = publishedPost(POST_ID, writer(WRITER_ID, "writer1"), current);
            current.disable();
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.of(post));
            given(categoryRepository.findById(CATEGORY_ID)).willReturn(Optional.of(current));
            var request = new PostDto.UpdateRequest(CATEGORY_ID, "수정한 제목", "본문", null, null, null);

            postService.updatePost(WRITER_ID, POST_ID, request);

            assertThat(post.getTitle()).isEqualTo("수정한 제목");
        }
    }

    // ===================================================
    // [API-105] 글 상태 변경
    // ===================================================
    @Nested
    @DisplayName("[API-105] 글 상태 변경")
    class ChangeStatus {

        @Test
        @DisplayName("임시저장 글을 발행하면 상태가 PUBLISHED로 바뀌고 발행일이 채워진다")
        void draftToPublished_success() {
            Post post = draftPost(POST_ID, writer(WRITER_ID, "writer1"));
            post.update(category(CATEGORY_ID, "backend", "Y"), "제목", "본문", null, null);
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.of(post));

            PostDto.StatusResponse result = postService.changeStatus(
                    WRITER_ID, POST_ID, new PostDto.StatusChangeRequest(PostStatus.PUBLISHED));

            assertThat(result.status()).isEqualTo(PostStatus.PUBLISHED);
            assertThat(result.publishedAt()).isNotNull();
        }

        @Test
        @DisplayName("카테고리가 없는 임시저장 글을 발행하면 400 INVALID_INPUT")
        void publishWithoutCategory_invalidInput() {
            Post post = draftPost(POST_ID, writer(WRITER_ID, "writer1"));
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.of(post));

            assertBusinessException(() -> postService.changeStatus(
                    WRITER_ID, POST_ID, new PostDto.StatusChangeRequest(PostStatus.PUBLISHED)), ErrorCode.INVALID_INPUT);
        }

        @Test
        @DisplayName("발행한 글을 임시저장으로 되돌리면 409 INVALID_POST_STATUS_TRANSITION")
        void publishedToDraft_conflict() {
            Post post = publishedPost(POST_ID, writer(WRITER_ID, "writer1"), category(CATEGORY_ID, "backend", "Y"));
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.of(post));

            assertBusinessException(() -> postService.changeStatus(
                    WRITER_ID, POST_ID, new PostDto.StatusChangeRequest(PostStatus.DRAFT)),
                    ErrorCode.INVALID_POST_STATUS_TRANSITION);
        }

        @Test
        @DisplayName("비공개로 바꿨다가 다시 발행해도 처음 발행일은 그대로다")
        void republish_keepsPublishedAt() {
            Post post = publishedPost(POST_ID, writer(WRITER_ID, "writer1"), category(CATEGORY_ID, "backend", "Y"));
            LocalDateTime firstPublishedAt = post.getPublishedAt();
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.of(post));

            postService.changeStatus(WRITER_ID, POST_ID, new PostDto.StatusChangeRequest(PostStatus.PRIVATE));
            postService.changeStatus(WRITER_ID, POST_ID, new PostDto.StatusChangeRequest(PostStatus.PUBLISHED));

            assertThat(post.getStatus()).isEqualTo(PostStatus.PUBLISHED);
            assertThat(post.getPublishedAt()).isEqualTo(firstPublishedAt);
        }

        @Test
        @DisplayName("작성자가 아니면 403 FORBIDDEN")
        void notOwner_forbidden() {
            Post post = publishedPost(POST_ID, writer(WRITER_ID, "writer1"), category(CATEGORY_ID, "backend", "Y"));
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.of(post));

            assertBusinessException(() -> postService.changeStatus(
                    OTHER_ID, POST_ID, new PostDto.StatusChangeRequest(PostStatus.PRIVATE)), ErrorCode.FORBIDDEN);
            assertThat(post.getStatus()).isEqualTo(PostStatus.PUBLISHED);
        }
    }

    // ===================================================
    // [API-106] 글 삭제
    // ===================================================
    @Nested
    @DisplayName("[API-106] 글 삭제")
    class DeletePost {

        @Test
        @DisplayName("작성자 본인이 삭제하면 상태가 DELETED로 바뀌고 삭제일이 기록된다 (소프트 삭제)")
        void owner_softDeleted() {
            Post post = publishedPost(POST_ID, writer(WRITER_ID, "writer1"), category(CATEGORY_ID, "backend", "Y"));
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.of(post));

            postService.deletePost(WRITER_ID, POST_ID);

            assertThat(post.getStatus()).isEqualTo(PostStatus.DELETED);
            assertThat(post.getDeletedAt()).isNotNull();
            then(postRepository).should(never()).delete(any(Post.class));
        }

        @Test
        @DisplayName("작성자가 아니면 403 FORBIDDEN")
        void notOwner_forbidden() {
            Post post = publishedPost(POST_ID, writer(WRITER_ID, "writer1"), category(CATEGORY_ID, "backend", "Y"));
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.of(post));

            assertBusinessException(() -> postService.deletePost(OTHER_ID, POST_ID), ErrorCode.FORBIDDEN);
            assertThat(post.isDeleted()).isFalse();
        }

        @Test
        @DisplayName("이미 삭제된 글이면 404 POST_NOT_FOUND")
        void alreadyDeleted_notFound() {
            given(postRepository.findByIdAndStatusNot(POST_ID, PostStatus.DELETED)).willReturn(Optional.empty());

            assertBusinessException(() -> postService.deletePost(WRITER_ID, POST_ID), ErrorCode.POST_NOT_FOUND);
        }
    }

    // ===================================================
    // 테스트 데이터 (DB 저장을 안 하니 id는 직접 넣어줌)
    // ===================================================

    private Member member(Long id, String username) {
        Member member = Member.builder()
                .email(username + "@test.com")
                .password("encoded-password")
                .username(username)
                .nickname(username + "닉네임")
                .build();
        ReflectionTestUtils.setField(member, "id", id);
        return member;
    }

    private Member writer(Long id, String username) {
        Member member = member(id, username);
        ReflectionTestUtils.setField(member, "role", MemberRole.WRITER);
        return member;
    }

    private Member admin(Long id, String username) {
        Member member = member(id, username);
        ReflectionTestUtils.setField(member, "role", MemberRole.ADMIN);
        return member;
    }

    private Category category(Long id, String slug, String useYn) {
        Category category = Category.builder().name(slug + "이름").slug(slug).sortOrder(1).useYn(useYn).build();
        ReflectionTestUtils.setField(category, "id", id);
        return category;
    }

    private Post publishedPost(Long id, Member writer, Category category) {
        Post post = Post.builder()
                .writer(writer)
                .category(category)
                .title("제목")
                .content("본문")
                .summary("요약")
                .status(PostStatus.PUBLISHED)
                .build();
        ReflectionTestUtils.setField(post, "id", id);
        return post;
    }

    private Post draftPost(Long id, Member writer) {
        Post post = Post.builder()
                .writer(writer)
                .title("제목")
                .status(PostStatus.DRAFT)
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
}
