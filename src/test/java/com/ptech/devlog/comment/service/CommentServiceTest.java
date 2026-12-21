package com.ptech.devlog.comment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ptech.devlog.comment.dto.CommentDto;
import com.ptech.devlog.comment.entity.Comment;
import com.ptech.devlog.comment.repository.CommentRepository;
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.repository.MemberRepository;
import com.ptech.devlog.post.Repository.PostRepository;
import com.ptech.devlog.post.entity.Post;
import com.ptech.devlog.post.entity.PostStatus;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

    @Mock
    private CommentRepository commentRepository;

    @Mock
    private PostRepository postRepository;

    @Mock
    private MemberRepository memberRepository;

    @InjectMocks
    private CommentService commentService;

    @Test
    @DisplayName("[API-202] 댓글을 작성하면 저장되고 commentCnt가 1 증가한다")
    void createComment_success_increasesCommentCount() {
        // given
        Long loginMemberId = 31L;
        Long postId = 1L;

        CommentDto.CreateRequest request = new CommentDto.CreateRequest("댓글작성 테스트", null);

        Post post = mock(Post.class);
        given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);

        Member writer = mock(Member.class);
        given(memberRepository.findById(loginMemberId)).willReturn(Optional.of(writer));

        Comment savedComment = mock(Comment.class);
        given(savedComment.getId()).willReturn(5L);
        given(commentRepository.save(any(Comment.class))).willReturn(savedComment);
        given(postRepository.increaseCommentCount(postId)).willReturn(1);

        // when
        commentService.createComment(loginMemberId, postId, request);

        // then
        then(commentRepository).should().save(any(Comment.class));
        then(postRepository).should().increaseCommentCount(postId);
    }

    @Test
    @DisplayName("[API-202] parentId를 주면 대댓글로 저장된다")
    void createComment_withParentId_savesReply() {
        // given
        Long loginMemberId = 31L;
        Long postId = 1L;
        Long parentId = 10L;

        CommentDto.CreateRequest request = new CommentDto.CreateRequest("대댓글 작성 테스트", parentId);

        Post post = mock(Post.class);
        given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);

        Member writer = mock(Member.class);
        given(memberRepository.findById(loginMemberId)).willReturn(Optional.of(writer));

        Comment parent = mock(Comment.class);
        given(commentRepository.findByIdAndDeletedYn(parentId, "N")).willReturn(Optional.of(parent));
        given(parent.getParent()).willReturn(null);
        given(parent.getPost()).willReturn(post);
        given(post.getId()).willReturn(postId);

        Comment savedComment = mock(Comment.class);
        given(savedComment.getId()).willReturn(11L);
        given(commentRepository.save(any(Comment.class))).willReturn(savedComment);
        given(postRepository.increaseCommentCount(postId)).willReturn(1);

        // when
        CommentDto.CreateResponse result = commentService.createComment(loginMemberId, postId, request);

        // then
        assertThat(result.commentId()).isEqualTo(11L);
        then(commentRepository).should().save(argThat(reply -> reply.getParent() == parent));
        then(postRepository).should().increaseCommentCount(postId);
    }

    @Test
    @DisplayName("[API-202] 대댓글에 답글을 달면 400 REPLY_DEPTH_EXCEEDED 예외가 발생한다")
    void createComment_replyToReply_throwsException() {
        // given
        Long loginMemberId = 31L;
        Long postId = 1L;
        Long parentId = 10L;

        CommentDto.CreateRequest request = new CommentDto.CreateRequest("대댓글 작성 테스트", parentId);

        Post post = mock(Post.class);
        given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);

        Member writer = mock(Member.class);
        given(memberRepository.findById(loginMemberId)).willReturn(Optional.of(writer));

        Comment parent = mock(Comment.class);
        given(commentRepository.findByIdAndDeletedYn(parentId, "N")).willReturn(Optional.of(parent));
        given(parent.getParent()).willReturn(mock(Comment.class));

        // when & then
        assertThatThrownBy(() -> commentService.createComment(loginMemberId, postId, request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.REPLY_DEPTH_EXCEEDED);
        then(commentRepository).should(never()).save(any(Comment.class));
        then(postRepository).should(never()).increaseCommentCount(postId);
    }

    @Test
    @DisplayName("[API-202] 부모 댓글이 다른 글이면 400 INVALID_INPUT 예외가 발생한다")
    void createComment_differentPost_throwsException() {
        // given
        Long loginMemberId = 31L;
        Long postId = 1L;
        Long otherPostId = 2L;
        Long parentId = 10L;

        CommentDto.CreateRequest request = new CommentDto.CreateRequest("대댓글 작성 테스트", parentId);

        Post post = mock(Post.class);
        given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);

        Member writer = mock(Member.class);
        given(memberRepository.findById(loginMemberId)).willReturn(Optional.of(writer));

        Comment parent = mock(Comment.class);
        given(commentRepository.findByIdAndDeletedYn(parentId, "N")).willReturn(Optional.of(parent));
        given(parent.getParent()).willReturn(null);

        Post otherPost = mock(Post.class);
        given(parent.getPost()).willReturn(otherPost);
        given(post.getId()).willReturn(postId);
        given(otherPost.getId()).willReturn(otherPostId);

        // when & then
        assertThatThrownBy(() -> commentService.createComment(loginMemberId, postId, request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);
        then(commentRepository).should(never()).save(any(Comment.class));
        then(postRepository).should(never()).increaseCommentCount(postId);
    }

    @Test
    @DisplayName("[API-202] 존재하지 않는 부모 댓글이면 404 COMMENT_NOT_FOUND 예외가 발생한다")
    void createComment_parentNotFound_throwsException() {
        // given
        Long loginMemberId = 31L;
        Long postId = 1L;
        Long parentId = 10L;

        CommentDto.CreateRequest request = new CommentDto.CreateRequest("대댓글 작성 테스트", parentId);

        Post post = mock(Post.class);
        given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);

        Member writer = mock(Member.class);
        given(memberRepository.findById(loginMemberId)).willReturn(Optional.of(writer));

        given(commentRepository.findByIdAndDeletedYn(parentId, "N")).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> commentService.createComment(loginMemberId, postId, request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.COMMENT_NOT_FOUND);
        then(commentRepository).should(never()).save(any(Comment.class));
        then(postRepository).should(never()).increaseCommentCount(postId);
    }

    @Test
    @DisplayName("[API-202] 발행 글이 아니면 404 POST_NOT_FOUND 예외가 발생한다")
    void createComment_unpublishedPost_throwsException() {
        // given
        Long loginMemberId = 31L;
        Long postId = 1L;

        CommentDto.CreateRequest request = new CommentDto.CreateRequest("댓글작성 테스트", null);

        Post post = mock(Post.class);
        given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.DRAFT);

        // when & then
        assertThatThrownBy(() -> commentService.createComment(loginMemberId, postId, request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.POST_NOT_FOUND);
        then(commentRepository).should(never()).save(any(Comment.class));
        then(postRepository).should(never()).increaseCommentCount(postId);
    }

    @Test
    @DisplayName("[API-202] 댓글 내용의 HTML 태그는 제거되어 저장된다 (NFR-005)")
    void createComment_htmlContent_removesHtmlTags() {
        // given
        Long loginMemberId = 31L;
        Long postId = 1L;

        CommentDto.CreateRequest request = new CommentDto.CreateRequest("<b>안녕하세요</b>", null);

        Post post = mock(Post.class);
        given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);

        Member writer = mock(Member.class);
        given(memberRepository.findById(loginMemberId)).willReturn(Optional.of(writer));

        Comment savedComment = mock(Comment.class);
        given(savedComment.getId()).willReturn(5L);
        given(commentRepository.save(any(Comment.class))).willReturn(savedComment);
        given(postRepository.increaseCommentCount(postId)).willReturn(1);

        // when
        commentService.createComment(loginMemberId, postId, request);

        // then
        then(commentRepository).should().save(
                argThat(comment -> "안녕하세요".equals(comment.getContent())));
    }

    @Test
    @DisplayName("[API-202] 작성에 성공하면 commentId를 반환한다")
    void createComment_success_returnsCommentId() {
        // given
        Long loginMemberId = 31L;
        Long postId = 1L;

        CommentDto.CreateRequest request = new CommentDto.CreateRequest("댓글작성 테스트", null);

        Post post = mock(Post.class);
        given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);

        Member writer = mock(Member.class);
        given(memberRepository.findById(loginMemberId)).willReturn(Optional.of(writer));

        Comment savedComment = mock(Comment.class);
        given(savedComment.getId()).willReturn(5L);
        given(commentRepository.save(any(Comment.class))).willReturn(savedComment);
        given(postRepository.increaseCommentCount(postId)).willReturn(1);

        // when
        CommentDto.CreateResponse result = commentService.createComment(loginMemberId, postId, request);

        // then
        assertThat(result.commentId()).isEqualTo(5L);
    }
}
