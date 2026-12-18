
package com.ptech.devlog.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.global.response.PageResponse;
import com.ptech.devlog.member.dto.MemberDto;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberRole;
import com.ptech.devlog.member.repository.MemberRepository;
import com.ptech.devlog.post.Repository.PostRepository;
import com.ptech.devlog.post.entity.Post;
import com.ptech.devlog.post.entity.PostStatus;

@ExtendWith(MockitoExtension.class)
class MyPostsServiceTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private PostRepository postRepository;

    @InjectMocks
    private MemberService memberService;

    private static final Long MEMBER_ID = 1L;

    private static final LocalDateTime CREATED_AT =
            LocalDateTime.of(2026, 12, 15, 10, 0);

    private Member writer;

    @BeforeEach
    void setUp() {

        writer = Member.builder()
                .email("my_posts_test@devlog.com")
                .password("encodedPassword")
                .username("my_posts_test")
                .nickname("작성자테스트")
                .build();

        ReflectionTestUtils.setField(
                writer, "id", MEMBER_ID);

        // 작성자 권한 부여
        writer.applyWriter("작성자 테스트 신청");
        writer.approveWriter();
    }

    // 테스트용 게시글 생성
    private Post createPost(
            Long postId,
            String title,
            PostStatus status,
            boolean hidden,
            LocalDateTime createdAt) {

        Post post = Post.builder()
                .writer(writer)
                .title(title)
                .content("테스트 게시글 본문입니다.")
                .summary("테스트 게시글 요약입니다.")
                .status(PostStatus.DRAFT)
                .build();

        ReflectionTestUtils.setField(
                post, "id", postId);

        ReflectionTestUtils.setField(
                post, "status", status);

        ReflectionTestUtils.setField(
                post, "createdAt", createdAt);

        if (hidden) {
            post.hide();
        }

        return post;
    }

    // 작성자 조회 설정
    private void mockWriter() {

        when(memberRepository.findById(MEMBER_ID))
                .thenReturn(Optional.of(writer));
    }

    // 전체 상태 게시글 조회 결과 설정
    private void mockAllPosts(List<Post> posts) {

        when(postRepository.findMyPosts(
                eq(MEMBER_ID),
                eq(PostStatus.DELETED),
                isNull(),
                any(Pageable.class)))
                .thenAnswer(invocation -> {

                    Pageable pageable =
                            invocation.getArgument(3);

                    return new PageImpl<>(
                            posts,
                            pageable,
                            posts.size());
                });
    }

    @Test
    @DisplayName("[API-016] 내가 쓴 글만 조회한다 (다른 작성자의 글 제외)")
    void getMyPosts_onlyOwnPosts() {

        // given
        mockWriter();

        Post first = createPost(
                1L,
                "내 첫 번째 게시글",
                PostStatus.PUBLISHED,
                false,
                CREATED_AT);

        Post second = createPost(
                2L,
                "내 두 번째 게시글",
                PostStatus.DRAFT,
                false,
                CREATED_AT.minusDays(1));

        mockAllPosts(List.of(first, second));

        // when
        PageResponse<MemberDto.MyPostItem> response =
                memberService.getMyPosts(
                        MEMBER_ID, null, 1, 10);

        // then
        assertThat(response.content())
                .hasSize(2)
                .extracting(MemberDto.MyPostItem::writerId)
                .containsOnly(MEMBER_ID);

        assertThat(response.content())
                .extracting(MemberDto.MyPostItem::id)
                .containsExactly(1L, 2L);

        assertThat(response.totalElements())
                .isEqualTo(2);

        // 로그인 회원 ID가 조회 조건으로 전달되는지 확인
        verify(postRepository).findMyPosts(
                eq(MEMBER_ID),
                eq(PostStatus.DELETED),
                isNull(),
                any(Pageable.class));
    }

    @Test
    @DisplayName("[API-016] 임시저장·비공개 글도 포함한다")
    void getMyPosts_includeDraftAndPrivate() {

        // given
        mockWriter();

        Post draft = createPost(
                1L,
                "임시저장 게시글",
                PostStatus.DRAFT,
                false,
                CREATED_AT);

        Post privatePost = createPost(
                2L,
                "비공개 게시글",
                PostStatus.PRIVATE,
                false,
                CREATED_AT.minusDays(1));

        mockAllPosts(List.of(draft, privatePost));

        // when
        PageResponse<MemberDto.MyPostItem> response =
                memberService.getMyPosts(
                        MEMBER_ID, null, 1, 10);

        // then
        assertThat(response.content())
                .hasSize(2)
                .extracting(MemberDto.MyPostItem::status)
                .containsExactly(
                        PostStatus.DRAFT,
                        PostStatus.PRIVATE);

        assertThat(response.totalElements())
                .isEqualTo(2);

        verify(postRepository).findMyPosts(
                eq(MEMBER_ID),
                eq(PostStatus.DELETED),
                isNull(),
                any(Pageable.class));
    }

    @Test
    @DisplayName("[API-016] 삭제된 글은 제외한다")
    void getMyPosts_excludeDeleted() {

        // given
        mockWriter();

        Post published = createPost(
                1L,
                "정상 게시글",
                PostStatus.PUBLISHED,
                false,
                CREATED_AT);

        mockAllPosts(List.of(published));

        // when
        PageResponse<MemberDto.MyPostItem> response =
                memberService.getMyPosts(
                        MEMBER_ID, null, 1, 10);

        // then
        assertThat(response.content())
                .hasSize(1)
                .extracting(MemberDto.MyPostItem::status)
                .doesNotContain(PostStatus.DELETED);

        // 삭제 제외 조건이 Repository에 전달되는지 확인
        verify(postRepository).findMyPosts(
                eq(MEMBER_ID),
                eq(PostStatus.DELETED),
                isNull(),
                any(Pageable.class));
    }

    @Test
    @DisplayName("[API-016] 숨김 처리된 글도 포함하고 hidden 값으로 표시한다")
    void getMyPosts_includeHidden() {

        // given
        mockWriter();

        Post hiddenPost = createPost(
                1L,
                "관리자 숨김 게시글",
                PostStatus.PUBLISHED,
                true,
                CREATED_AT);

        Post normalPost = createPost(
                2L,
                "일반 게시글",
                PostStatus.PUBLISHED,
                false,
                CREATED_AT.minusDays(1));

        mockAllPosts(List.of(hiddenPost, normalPost));

        // when
        PageResponse<MemberDto.MyPostItem> response =
                memberService.getMyPosts(
                        MEMBER_ID, null, 1, 10);

        // then
        assertThat(response.content())
                .hasSize(2);

        assertThat(response.content().get(0).hidden())
                .isTrue();

        assertThat(response.content().get(1).hidden())
                .isFalse();

        assertThat(response.content().get(0).status())
                .isEqualTo(PostStatus.PUBLISHED);
    }

    @Test
    @DisplayName("[API-016] status 조건으로 걸러서 조회할 수 있다")
    void getMyPosts_filterByStatus() {

        // given
        mockWriter();

        Post draft = createPost(
                1L,
                "임시저장 게시글",
                PostStatus.DRAFT,
                false,
                CREATED_AT);

        when(postRepository.findMyPosts(
                eq(MEMBER_ID),
                eq(PostStatus.DELETED),
                eq(PostStatus.DRAFT),
                any(Pageable.class)))
                .thenAnswer(invocation -> {

                    Pageable pageable =
                            invocation.getArgument(3);

                    return new PageImpl<>(
                            List.of(draft),
                            pageable,
                            1);
                });

        // when
        PageResponse<MemberDto.MyPostItem> response =
                memberService.getMyPosts(
                        MEMBER_ID,
                        PostStatus.DRAFT,
                        1,
                        10);

        // then
        assertThat(response.content())
                .hasSize(1)
                .extracting(MemberDto.MyPostItem::status)
                .containsOnly(PostStatus.DRAFT);

        assertThat(response.totalElements())
                .isEqualTo(1);

        // 상태 필터가 정확하게 전달되는지 확인
        verify(postRepository).findMyPosts(
                eq(MEMBER_ID),
                eq(PostStatus.DELETED),
                eq(PostStatus.DRAFT),
                any(Pageable.class));
    }

    @Test
    @DisplayName("[API-016] 각 항목에 status, hidden, createdAt이 담긴다")
    void getMyPosts_responseFields() {

        // given
        mockWriter();

        Post post = createPost(
                1L,
                "응답 필드 확인 게시글",
                PostStatus.PUBLISHED,
                true,
                CREATED_AT);

        ReflectionTestUtils.setField(
                post, "viewCnt", 30);

        ReflectionTestUtils.setField(
                post, "likeCnt", 4);

        ReflectionTestUtils.setField(
                post, "commentCnt", 3);

        when(postRepository.findMyPosts(
                eq(MEMBER_ID),
                eq(PostStatus.DELETED),
                isNull(),
                any(Pageable.class)))
                .thenAnswer(invocation -> {

                    Pageable pageable =
                            invocation.getArgument(3);

                    return new PageImpl<>(
                            List.of(post),
                            pageable,
                            3);
                });

        // when
        PageResponse<MemberDto.MyPostItem> response =
                memberService.getMyPosts(
                        MEMBER_ID, null, 2, 1);

        // then
        assertThat(response.content())
                .hasSize(1);

        MemberDto.MyPostItem item =
                response.content().get(0);

        // API-016 추가 필드 확인
        assertThat(item.status())
                .isEqualTo(PostStatus.PUBLISHED);

        assertThat(item.hidden())
                .isTrue();

        assertThat(item.createdAt())
                .isEqualTo(CREATED_AT);

        // 기존 피드 필드 확인
        assertThat(item.id()).isEqualTo(1L);

        assertThat(item.title())
                .isEqualTo("응답 필드 확인 게시글");

        assertThat(item.writerId())
                .isEqualTo(MEMBER_ID);

        assertThat(item.writerUsername())
                .isEqualTo(writer.getUsername());

        assertThat(item.writerNickname())
                .isEqualTo(writer.getNickname());

        assertThat(item.viewCnt()).isEqualTo(30);
        assertThat(item.likeCnt()).isEqualTo(4);
        assertThat(item.commentCnt()).isEqualTo(3);

        // 페이징 응답 확인
        assertThat(response.page()).isEqualTo(2);
        assertThat(response.size()).isEqualTo(1);
        assertThat(response.totalElements()).isEqualTo(3);
        assertThat(response.totalPages()).isEqualTo(3);
        assertThat(response.hasNext()).isTrue();

        // 실제 Repository에 전달된 페이징 조건 확인
        ArgumentCaptor<Pageable> pageableCaptor =
                ArgumentCaptor.forClass(Pageable.class);

        verify(postRepository).findMyPosts(
                eq(MEMBER_ID),
                eq(PostStatus.DELETED),
                isNull(),
                pageableCaptor.capture());

        Pageable pageable = pageableCaptor.getValue();

        assertThat(pageable.getPageNumber())
                .isEqualTo(1);

        assertThat(pageable.getPageSize())
                .isEqualTo(1);

        assertThat(pageable.getSort())
                .isEqualTo(
                        Sort.by(
                                Sort.Direction.DESC,
                                "createdAt",
                                "id"));
    }

    @Test
    @DisplayName("[API-016] WRITER가 아니면 403 FORBIDDEN 예외가 발생한다")
    void getMyPosts_forbidden() {

        // given
        Member user = Member.builder()
                .email("normal_user@devlog.com")
                .password("encodedPassword")
                .username("normal_user")
                .nickname("일반회원")
                .build();

        Member admin = Member.builder()
                .email("admin_test@devlog.com")
                .password("encodedPassword")
                .username("admin_test")
                .nickname("관리자")
                .build();

        ReflectionTestUtils.setField(
                user, "id", 2L);

        ReflectionTestUtils.setField(
                admin, "id", 3L);

        ReflectionTestUtils.setField(
                admin, "role", MemberRole.ADMIN);

        when(memberRepository.findById(2L))
                .thenReturn(Optional.of(user));

        when(memberRepository.findById(3L))
                .thenReturn(Optional.of(admin));

        // when & then - 일반 회원
        assertThatThrownBy(() ->
                memberService.getMyPosts(
                        2L, null, 1, 10))
                .isInstanceOf(BusinessException.class)
                .satisfies(exception ->
                        assertThat(
                                ((BusinessException) exception)
                                        .getErrorCode())
                                .isEqualTo(ErrorCode.FORBIDDEN));

        // when & then - 관리자
        assertThatThrownBy(() ->
                memberService.getMyPosts(
                        3L, null, 1, 10))
                .isInstanceOf(BusinessException.class)
                .satisfies(exception ->
                        assertThat(
                                ((BusinessException) exception)
                                        .getErrorCode())
                                .isEqualTo(ErrorCode.FORBIDDEN));

        // 권한이 없으면 게시글 조회 자체가 실행되지 않음
        verifyNoInteractions(postRepository);
    }
}
