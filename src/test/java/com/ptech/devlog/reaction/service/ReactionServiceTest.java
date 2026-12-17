package com.ptech.devlog.reaction.service;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.mockito.BDDMockito.then;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ptech.devlog.bookmark.entity.Bookmark;
import com.ptech.devlog.bookmark.repository.BookmarkRepository;
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.like.entity.PostLike;
import com.ptech.devlog.like.repository.PostLikeRepository;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.repository.MemberRepository;
import com.ptech.devlog.post.entity.Post;
import com.ptech.devlog.post.entity.PostStatus;
import com.ptech.devlog.post.Repository.PostRepository;
import com.ptech.devlog.reaction.dto.ReactionDto;

@ExtendWith(MockitoExtension.class)
class ReactionServiceTest {
    @Mock
    private PostLikeRepository postLikeRepository;
    @Mock
    private PostRepository postRepository;
    @Mock
    private MemberRepository memberRepository;
    @Mock
    private BookmarkRepository bookmarkRepository;

    @InjectMocks
    private ReactionService reactionService;

    @Test
    @DisplayName("[API-107] 좋아요하면 liked true와 1 증가한 likeCount를 반환한다")
    void like_success_returnsLikeResponse() {
        // given
        Long loginMemberId = 31L;
        Long postId = 1L;

        Post post = mock(Post.class);

        given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);

        given(postLikeRepository.existsByPost_IdAndMember_Id(postId, loginMemberId)).willReturn(false);

        Member member = mock(Member.class);

        given(memberRepository.findById(loginMemberId)).willReturn(Optional.of(member));

        given(postRepository.increaseLikeCount(postId)).willReturn(1);

        given(postRepository.findLikeCountById(postId)).willReturn(13);

        // when
        ReactionDto.LikeResponse result = reactionService.like(loginMemberId, postId);

        // then
        assertThat(result.liked()).isTrue();
        assertThat(result.likeCount()).isEqualTo(13);
    }

    @Test
    @DisplayName("[API-107] 존재하지 않는 글이면 404 POST_NOT_FOUND 예외가 발생한다")
    void like_postNotFound_throwsException() {
        // given
        Long loginMemberId = 31L;
        Long postId = 1L;

        given(postRepository.findById(postId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> reactionService.like(loginMemberId, postId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.POST_NOT_FOUND);
    }

    @Test
    @DisplayName("[API-107] 이미 좋아요한 글이면 409 ALREADY_LIKED 예외가 발생한다")
    void like_alreadyLiked_throwsException() {
        // given
        Long loginMemberId = 31L;
        Long postId = 1L;

        Post post = mock(Post.class);

        given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);

        given(postLikeRepository.existsByPost_IdAndMember_Id(postId, loginMemberId)).willReturn(true);

        // when & then
        assertThatThrownBy(() -> reactionService.like(loginMemberId, postId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ALREADY_LIKED);
    }

    @Test
    @DisplayName("[API-108] 좋아요하지 않은 글을 취소하면 404 LIKE_NOT_FOUND 예외가 발생한다")
    void unlike_likeNotFound_throwsException() {
        // given
        Long loginMemberId = 31L;
        Long postId = 1L;

        given(postLikeRepository.findByPost_IdAndMember_Id(postId, loginMemberId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> reactionService.unlike(loginMemberId, postId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.LIKE_NOT_FOUND);
    }

    @Test
    @DisplayName("[API-108] 좋아요를 취소하면 liked false와 1 감소한 likeCount를 반환한다")
    void unlike_success_returnsLikeResponse() {
        // given
        Long loginMemberId = 31L;
        Long postId = 1L;

        PostLike postLike = mock(PostLike.class);

        given(postLikeRepository.findByPost_IdAndMember_Id(postId, loginMemberId)).willReturn(Optional.of(postLike));
        given(postRepository.decreaseLikeCount(postId)).willReturn(1);
        given(postRepository.findLikeCountById(postId)).willReturn(12);

        // when
        ReactionDto.LikeResponse result = reactionService.unlike(loginMemberId, postId);

        // then
        assertThat(result.liked()).isFalse();
        assertThat(result.likeCount()).isEqualTo(12);

        then(postLikeRepository).should().delete(postLike);
        then(postRepository).should().decreaseLikeCount(postId);
    }

    @Test
    @DisplayName("[API-107] 실패하면 좋아요 저장과 likeCount 증가가 호출되지 않는다")
    void like_failure_neverSaveAndIncreaseLikeCount() {
        // given
        Long loginMemberId = 31L;
        Long postId = 1L;

        Post post = mock(Post.class);

        given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);

        given(postLikeRepository.existsByPost_IdAndMember_Id(postId, loginMemberId)).willReturn(true);

        // when & then
        assertThatThrownBy(() -> reactionService.like(loginMemberId, postId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ALREADY_LIKED);

        then(postLikeRepository).should(never()).saveAndFlush(any(PostLike.class));
        then(postRepository).should(never()).increaseLikeCount(postId);
    }

    @ParameterizedTest
    @CsvSource({
        "DRAFT, false",
        "PRIVATE, false",
        "DELETED, false",
        "PUBLISHED, true"
    })
    @DisplayName("[API-107] 발행 글이 아니면(DRAFT·PRIVATE·삭제·숨김) 404 POST_NOT_FOUND 예외가 발생한다")
    void like_unavailablePost_throwsException(PostStatus status, boolean hidden) {
        // given
        Long loginMemberId = 31L;
        Long postId = 1L;

        Post post = mock(Post.class);

        given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(status);

        if (status == PostStatus.PUBLISHED) {
            given(post.isHidden()).willReturn(hidden);
        }

        // when & then
        assertThatThrownBy(() -> reactionService.like(loginMemberId, postId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.POST_NOT_FOUND);
    }

    @Test
    @DisplayName("[API-109] 북마크하면 bookmarked true를 반환한다")
    void bookmark_success_returnsBookmarkResponse() {
        // given
        Long loginMemberId = 31L;
        Long postId = 1L;

        Post post = mock(Post.class);

        given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);

        given(bookmarkRepository.existsByPost_IdAndMember_Id(postId, loginMemberId)).willReturn(false);

        Member member = mock(Member.class);

        given(memberRepository.findById(loginMemberId)).willReturn(Optional.of(member));

        // when
        ReactionDto.BookmarkResponse result = reactionService.bookmark(loginMemberId, postId);

        // then
        assertThat(result.bookmarked()).isTrue();
    }

    @Test
    @DisplayName("[API-109] 이미 북마크한 글이면 409 ALREADY_BOOKMARKED 예외가 발생한다")
    void bookmark_alreadyBookmarked_throwsException() {
        // given
        Long loginMemberId = 31L;
        Long postId = 1L;

        Post post = mock(Post.class);

        given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);

        given(bookmarkRepository.existsByPost_IdAndMember_Id(postId, loginMemberId)).willReturn(true);

        // when & then
        assertThatThrownBy(() -> reactionService.bookmark(loginMemberId, postId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.ALREADY_BOOKMARKED);
    }

    @ParameterizedTest
    @CsvSource({
        "DRAFT, false",
        "PRIVATE, false",
        "DELETED, false",
        "PUBLISHED, true"
    })
    @DisplayName("[API-109] 발행 글이 아니면(DRAFT·PRIVATE·삭제·숨김) 404 POST_NOT_FOUND 예외가 발생한다")
    void bookmark_unavailablePost(PostStatus status, boolean hidden) {
        // given
        Long loginMemberId = 31L;
        Long postId = 1L;

        Post post = mock(Post.class);

        given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(status);

        if (status == PostStatus.PUBLISHED) {
            given(post.isHidden()).willReturn(hidden);
        }

        // when & then
        assertThatThrownBy(() -> reactionService.bookmark(loginMemberId, postId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.POST_NOT_FOUND);
    }

    @Test
    @DisplayName("[API-109] 존재하지 않는 글이면 404 POST_NOT_FOUND 예외가 발생한다")
    void bookmark_postNotFound_throwsException() {
        // given
        Long loginMemberId = 31L;
        Long postId = 1L;

        given(postRepository.findById(postId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> reactionService.bookmark(loginMemberId, postId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.POST_NOT_FOUND);
    }

    @Test
    @DisplayName("[API-110] 북마크를 취소하면 bookmarked false를 반환한다")
    void unbookmark_success_returnsBookmarkResponse() {
        // given
        Long loginMemberId = 31L;
        Long postId = 1L;

        Bookmark bookmark = mock(Bookmark.class);

        given(bookmarkRepository.findByPost_IdAndMember_Id(postId, loginMemberId)).willReturn(Optional.of(bookmark));

        // when
        ReactionDto.BookmarkResponse result = reactionService.unbookmark(loginMemberId, postId);

        // then
        assertThat(result.bookmarked()).isFalse();

        then(bookmarkRepository).should().delete(bookmark);
    }

    @Test
    @DisplayName("[API-110] 북마크하지 않은 글을 취소하면 404 BOOKMARK_NOT_FOUND 예외가 발생한다")
    void unbookmark_likeNotFound_throwsException() {
        // given
        Long loginMemberId = 31L;
        Long postId = 1L;

        given(bookmarkRepository.findByPost_IdAndMember_Id(postId, loginMemberId)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> reactionService.unbookmark(loginMemberId, postId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.BOOKMARK_NOT_FOUND);
    }
}
