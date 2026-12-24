package com.ptech.devlog.comment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import com.ptech.devlog.comment.dto.CommentDto;
import com.ptech.devlog.comment.entity.Comment;
import com.ptech.devlog.comment.repository.CommentRepository;
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.global.response.PageResponse;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberRole;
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
        given(commentRepository.findForUpdateByIdAndDeletedYn(parentId, "N"))
                .willReturn(Optional.of(parent));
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
        given(commentRepository.findForUpdateByIdAndDeletedYn(parentId, "N"))
                .willReturn(Optional.of(parent));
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
        given(commentRepository.findForUpdateByIdAndDeletedYn(parentId, "N"))
                .willReturn(Optional.of(parent));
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

        given(commentRepository.findForUpdateByIdAndDeletedYn(parentId, "N"))
                .willReturn(Optional.empty());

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
    
    @Test
    @DisplayName("[API-201] 발행 글이 아니면 404 POST_NOT_FOUND 예외가 발생한다")
    void getComments_unpublishedPost_throwsException() {

        // given
        Long loginMemberId = 31L;
        Long postId = 1L;

        Post post = mock(Post.class);
        
        given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.DRAFT);
    	
        // when & then
        assertThatThrownBy(() -> commentService.getComments(postId, loginMemberId, 1, 20))
        									   .isInstanceOf(BusinessException.class)
        						               .extracting("errorCode")
        						               .isEqualTo(ErrorCode.POST_NOT_FOUND);

        then(commentRepository).should(never()).findRootCommentsByPostId(any(), any());
    }
    
    @Test
    @DisplayName("[API-201] 숨김 게시글이면 404 POST_NOT_FOUND 예외가 발생한다")
    void getComments_hiddenPost_throwsException() {

        // given
    	Long loginMemberId = 31L;
    	Long postId = 1L;

    	Post post = mock(Post.class);
    	given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(true);

        // when & then
        assertThatThrownBy(() -> commentService.getComments(postId, loginMemberId, 1, 20))
											   .isInstanceOf(BusinessException.class)
										       .extracting("errorCode")
										       .isEqualTo(ErrorCode.POST_NOT_FOUND);

		then(commentRepository).should(never()).findRootCommentsByPostId(any(), any());
    }
    
    @Test
    @DisplayName("[API-201] 댓글이 없으면 빈 목록을 반환한다")
    void getComments_noComments_returnsEmptyPage() {

        // given
    	Long loginMemberId = null;
    	Long postId = 1L;

    	Post post = mock(Post.class);
    	given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);
        given(commentRepository.findRootCommentsByPostId(any(), any())).willReturn(Page.empty());

        // when
        PageResponse<CommentDto.CommentResponse> result = commentService.getComments(postId, loginMemberId, 1, 20);

        // then
        assertThat(result.content()).isEmpty();
        assertThat(result.totalElements()).isEqualTo(0L);
        then(commentRepository).should(never()).findRepliesByParentIds(any());
    }
    
    @Test
    @DisplayName("[API-201] 일반 댓글이 있으면 댓글 목록을 반환한다")
    void getComments_withComment_returnsCommentList() {

        // given
    	Long loginMemberId = 31L;
    	Long postId = 1L;

    	Post post = mock(Post.class);
    	given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);
        
        Comment comment = mock(Comment.class);
        given(comment.getId()).willReturn(10L);
        given(comment.getContent()).willReturn("일반 댓글 테스트");
        
        Member writer = mock(Member.class);
        given(comment.getWriter()).willReturn(writer);
        given(writer.getNickname()).willReturn("테스트작성자");
        
        Page<Comment> commentPage = new PageImpl<>(List.of(comment));
        given(commentRepository.findRootCommentsByPostId(any(), any())).willReturn(commentPage);
        given(commentRepository.findRepliesByParentIds(List.of(10L))).willReturn(List.of());
        
        Member loginMember = mock(Member.class);
        given(memberRepository.findById(loginMemberId)).willReturn(Optional.of(loginMember));
        given(loginMember.getRole()).willReturn(MemberRole.USER);
        
        // when
        PageResponse<CommentDto.CommentResponse> result = commentService.getComments(postId, loginMemberId, 1, 20);
        
        // then
        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).commentId()).isEqualTo(10L);
        assertThat(result.content().get(0).content()).isEqualTo("일반 댓글 테스트");
        assertThat(result.content().get(0).writer().nickname()).isEqualTo("테스트작성자");
        assertThat(result.content().get(0).replies()).isEmpty();
    }
    
    @Test
    @DisplayName("[API-201] 대댓글은 부모 댓글의 replies에 포함된다")
    void getComments_withReply_returnsReplyUnderParent() {

        // given
    	Long loginMemberId = null;
    	Long postId = 1L;

    	Post post = mock(Post.class);
    	given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);
        
        Comment comment = mock(Comment.class);
        given(comment.getId()).willReturn(10L);
        given(comment.getContent()).willReturn("일반 댓글 테스트");
        
        Comment reply = mock(Comment.class);
        given(reply.getId()).willReturn(11L);
        given(reply.getContent()).willReturn("대댓글 테스트");
        given(reply.getParent()).willReturn(comment);
        
        Member writer = mock(Member.class);
        given(comment.getWriter()).willReturn(writer);
        given(reply.getWriter()).willReturn(writer);
        
        Page<Comment> commentPage = new PageImpl<>(List.of(comment));
        given(commentRepository.findRootCommentsByPostId(any(), any())).willReturn(commentPage);
        given(commentRepository.findRepliesByParentIds(List.of(10L))).willReturn(List.of(reply));

        // when
        PageResponse<CommentDto.CommentResponse> result = commentService.getComments(postId, loginMemberId, 1, 20);

        // then
        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).commentId()).isEqualTo(10L);
        assertThat(result.content().get(0).replies()).hasSize(1);
        assertThat(result.content().get(0).replies().get(0).commentId()).isEqualTo(11L);
    }
    
    @Test
    @DisplayName("[API-201] 숨김 댓글은 관리자 숨김 문구로 반환한다")
    void getComments_hiddenComment_returnsHiddenMessage() {

        // given
    	Long loginMemberId = 31L;
    	Long postId = 1L;

    	Post post = mock(Post.class);
    	given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);
        
        Comment comment = mock(Comment.class);
        given(comment.getId()).willReturn(10L);
        given(comment.isDeleted()).willReturn(false);
        given(comment.isHidden()).willReturn(true);

        Member writer = mock(Member.class);
        given(comment.getWriter()).willReturn(writer);
        
        Page<Comment> commentPage = new PageImpl<>(List.of(comment));
        given(commentRepository.findRootCommentsByPostId(any(), any())).willReturn(commentPage);
        given(commentRepository.findRepliesByParentIds(List.of(10L))).willReturn(List.of());

        Member loginMember = mock(Member.class);
        given(memberRepository.findById(loginMemberId)).willReturn(Optional.of(loginMember));
        given(loginMember.getRole()).willReturn(MemberRole.USER);

        // when
        PageResponse<CommentDto.CommentResponse> result = commentService.getComments(postId, loginMemberId, 1, 20);

        // then
        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).content()).isEqualTo("관리자에 의해 숨겨진 댓글입니다.");
    }
    
    @Test
    @DisplayName("[API-201] 삭제된 댓글은 삭제 문구로 표시하고 작성자 정보를 제거한다")
    void getComments_deletedComment_returnsDeletedMessage() {

        // given
    	Long loginMemberId = null;
    	Long postId = 1L;

    	Post post = mock(Post.class);
    	given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);
        
        Comment comment = mock(Comment.class);
        given(comment.getId()).willReturn(10L);
        given(comment.isDeleted()).willReturn(true);
        
        Comment reply = mock(Comment.class);
        given(reply.getId()).willReturn(11L);
        given(reply.getContent()).willReturn("대댓글 테스트");
        given(reply.getParent()).willReturn(comment);

        Member writer = mock(Member.class);
        given(reply.getWriter()).willReturn(writer);

        Page<Comment> commentPage = new PageImpl<>(List.of(comment));
        given(commentRepository.findRootCommentsByPostId(any(), any())).willReturn(commentPage);
        given(commentRepository.findRepliesByParentIds(List.of(10L))).willReturn(List.of(reply));

        // when
        PageResponse<CommentDto.CommentResponse> result = commentService.getComments(postId, loginMemberId, 1, 20);
        // then
        assertThat(result.content()).hasSize(1);
        CommentDto.CommentResponse parent = result.content().get(0);
        assertThat(parent.content()).isEqualTo("삭제된 댓글입니다.");
        assertThat(parent.writer()).isNull();
        assertThat(parent.deleted()).isTrue();
        assertThat(parent.replies()).hasSize(1);
        assertThat(parent.replies().get(0).commentId()).isEqualTo(11L);
    }
    
    @Test
    @DisplayName("[API-201] 댓글 작성자 본인이면 isOwner와 canDelete가 true다")
    void getComments_commentOwner_returnsOwnerAndCanDeleteTrue() {
    	
        // given
    	Long loginMemberId = 31L;
    	Long postId = 1L;

    	Post post = mock(Post.class);
    	given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);
        
        Comment comment = mock(Comment.class);
        given(comment.getId()).willReturn(10L);
        given(comment.getContent()).willReturn("일반 댓글 테스트");
        given(comment.isWrittenBy(loginMemberId)).willReturn(true);
        
        Member writer = mock(Member.class);
        given(comment.getWriter()).willReturn(writer);
        given(writer.getNickname()).willReturn("테스트작성자");
        
        Page<Comment> commentPage = new PageImpl<>(List.of(comment));
        given(commentRepository.findRootCommentsByPostId(any(), any())).willReturn(commentPage);
        given(commentRepository.findRepliesByParentIds(List.of(10L))).willReturn(List.of());
        
        Member loginMember = mock(Member.class);
        given(memberRepository.findById(loginMemberId)).willReturn(Optional.of(loginMember));
        given(loginMember.getRole()).willReturn(MemberRole.USER);
        
        // when
        PageResponse<CommentDto.CommentResponse> result = commentService.getComments(postId, loginMemberId, 1, 20);
        
        // then
        assertThat(result.content()).hasSize(1);
        
        CommentDto.CommentResponse response = result.content().get(0);

        assertThat(response.isOwner()).isTrue();
        assertThat(response.canDelete()).isTrue();
    }
    
    @Test
    @DisplayName("[API-201] 게시글 작성자는 다른 회원의 댓글을 삭제할 수 있다")
    void getComments_postOwner_returnsCanDeleteTrue() {
    	
        // given
    	Long loginMemberId = 31L;
    	Long postId = 1L;

    	Post post = mock(Post.class);
    	given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);
        given(post.isWrittenBy(loginMemberId)).willReturn(true);
        
        Comment comment = mock(Comment.class);
        given(comment.getId()).willReturn(10L);
        given(comment.getContent()).willReturn("일반 댓글 테스트");
        given(comment.isWrittenBy(loginMemberId)).willReturn(false);
        
        Member writer = mock(Member.class);
        given(comment.getWriter()).willReturn(writer);
        given(writer.getNickname()).willReturn("테스트작성자");
        
        Page<Comment> commentPage = new PageImpl<>(List.of(comment));
        given(commentRepository.findRootCommentsByPostId(any(), any())).willReturn(commentPage);
        given(commentRepository.findRepliesByParentIds(List.of(10L))).willReturn(List.of());
        
        Member loginMember = mock(Member.class);
        given(memberRepository.findById(loginMemberId)).willReturn(Optional.of(loginMember));
        given(loginMember.getRole()).willReturn(MemberRole.USER);
        
        // when
        PageResponse<CommentDto.CommentResponse> result = commentService.getComments(postId, loginMemberId, 1, 20);
        
        // then
        assertThat(result.content()).hasSize(1);
        
        CommentDto.CommentResponse response = result.content().get(0);

        assertThat(response.isOwner()).isFalse();
        assertThat(response.canDelete()).isTrue();
    }

    @Test
    @DisplayName("[API-201] 관리자는 다른 회원의 댓글을 삭제할 수 있다")
    void getComments_admin_returnsCanDeleteTrue() {
    	
        // given
    	Long loginMemberId = 31L;
    	Long postId = 1L;

    	Post post = mock(Post.class);
    	given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);
        given(post.isWrittenBy(loginMemberId)).willReturn(false);
        
        Comment comment = mock(Comment.class);
        given(comment.getId()).willReturn(10L);
        given(comment.getContent()).willReturn("일반 댓글 테스트");
        given(comment.isWrittenBy(loginMemberId)).willReturn(false);
        
        Member writer = mock(Member.class);
        given(comment.getWriter()).willReturn(writer);
        given(writer.getNickname()).willReturn("테스트작성자");
        
        Page<Comment> commentPage = new PageImpl<>(List.of(comment));
        given(commentRepository.findRootCommentsByPostId(any(), any())).willReturn(commentPage);
        given(commentRepository.findRepliesByParentIds(List.of(10L))).willReturn(List.of());
        
        Member loginMember = mock(Member.class);
        given(memberRepository.findById(loginMemberId)).willReturn(Optional.of(loginMember));
        given(loginMember.getRole()).willReturn(MemberRole.ADMIN);
        
        // when
        PageResponse<CommentDto.CommentResponse> result = commentService.getComments(postId, loginMemberId, 1, 20);
        
        // then
        assertThat(result.content()).hasSize(1);
        
        CommentDto.CommentResponse response = result.content().get(0);

        assertThat(response.isOwner()).isFalse();
        assertThat(response.canDelete()).isTrue();
    }
    
    @Test
    @DisplayName("[API-201] 권한이 없는 일반 회원은 댓글을 삭제할 수 없다")
    void getComments_otherMember_returnsCanDeleteFalse() {
    	
        // given
    	Long loginMemberId = 31L;
    	Long postId = 1L;

    	Post post = mock(Post.class);
    	given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);
        given(post.isWrittenBy(loginMemberId)).willReturn(false);
        
        Comment comment = mock(Comment.class);
        given(comment.getId()).willReturn(10L);
        given(comment.getContent()).willReturn("일반 댓글 테스트");
        given(comment.isWrittenBy(loginMemberId)).willReturn(false);
        
        Member writer = mock(Member.class);
        given(comment.getWriter()).willReturn(writer);
        given(writer.getNickname()).willReturn("테스트작성자");
        
        Page<Comment> commentPage = new PageImpl<>(List.of(comment));
        given(commentRepository.findRootCommentsByPostId(any(), any())).willReturn(commentPage);
        given(commentRepository.findRepliesByParentIds(List.of(10L))).willReturn(List.of());
        
        Member loginMember = mock(Member.class);
        given(memberRepository.findById(loginMemberId)).willReturn(Optional.of(loginMember));
        given(loginMember.getRole()).willReturn(MemberRole.USER);
        
        // when
        PageResponse<CommentDto.CommentResponse> result = commentService.getComments(postId, loginMemberId, 1, 20);
        
        // then
        assertThat(result.content()).hasSize(1);
        
        CommentDto.CommentResponse response = result.content().get(0);

        assertThat(response.isOwner()).isFalse();
        assertThat(response.canDelete()).isFalse();
    }
    
    @Test
    @DisplayName("[API-201] 비회원에게는 isOwner, canDelete가 false다")
    void getComments_guest_returnsOwnerAndCanDeleteFalse() {
    	
        // given
    	Long loginMemberId = null;
    	Long postId = 1L;

    	Post post = mock(Post.class);
    	given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);
        
        Comment comment = mock(Comment.class);
        given(comment.getId()).willReturn(10L);
        given(comment.getContent()).willReturn("일반 댓글 테스트");
        
        Member writer = mock(Member.class);
        given(comment.getWriter()).willReturn(writer);
        given(writer.getNickname()).willReturn("테스트작성자");
        
        Page<Comment> commentPage = new PageImpl<>(List.of(comment));
        given(commentRepository.findRootCommentsByPostId(any(), any())).willReturn(commentPage);
        given(commentRepository.findRepliesByParentIds(List.of(10L))).willReturn(List.of());
        
        // when
        PageResponse<CommentDto.CommentResponse> result = commentService.getComments(postId, loginMemberId, 1, 20);
        
        // then
        assertThat(result.content()).hasSize(1);
        
        CommentDto.CommentResponse response = result.content().get(0);

        assertThat(response.isOwner()).isFalse();
        assertThat(response.canDelete()).isFalse();
    }
    
    @Test
    @DisplayName("[API-201] 대댓글은 페이지 크기 계산에 포함되지 않는다")
    void getComments_repliesExcludedFromPageSize() {
    	
        // given
    	Long loginMemberId = null;
    	Long postId = 1L;

    	Post post = mock(Post.class);
    	given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);
        
        Comment comment = mock(Comment.class);
        given(comment.getId()).willReturn(10L);
        given(comment.getContent()).willReturn("일반 댓글 테스트");
        
        Comment reply = mock(Comment.class);
        given(reply.getId()).willReturn(11L);
        given(reply.getContent()).willReturn("대댓글 테스트");
        given(reply.getParent()).willReturn(comment);
        
        Member writer = mock(Member.class);
        given(comment.getWriter()).willReturn(writer);
        given(reply.getWriter()).willReturn(writer);
        
        Page<Comment> commentPage = new PageImpl<>(List.of(comment), PageRequest.of(0, 1), 1L);
        given(commentRepository.findRootCommentsByPostId(any(), any())).willReturn(commentPage);
        given(commentRepository.findRepliesByParentIds(List.of(10L))).willReturn(List.of(reply));

        // when
        PageResponse<CommentDto.CommentResponse> result = commentService.getComments(postId, loginMemberId, 1, 1);

        // then
        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).replies()).hasSize(1);
        
        assertThat(result.totalElements()).isEqualTo(1L);
        assertThat(result.totalPages()).isEqualTo(1);
    }
    
    @Test
    @DisplayName("[API-201] 일반 댓글은 등록순으로 페이징해서 조회한다")
    void getComments_returnsCommentsInCreatedOrder() {
    	
        // given
    	Long loginMemberId = null;
    	Long postId = 1L;

    	Post post = mock(Post.class);
    	given(postRepository.findById(postId)).willReturn(Optional.of(post));
        given(post.getStatus()).willReturn(PostStatus.PUBLISHED);
        given(post.isHidden()).willReturn(false);
        given(commentRepository.findRootCommentsByPostId(any(), any())).willReturn(Page.empty());

        // when
        commentService.getComments(postId, loginMemberId, 2, 10);
        
        // then
        PageRequest expectedPageable = PageRequest.of(1, 10, Sort.by(Sort.Direction.ASC, "createdAt", "id"));
        then(commentRepository).should().findRootCommentsByPostId(postId, expectedPageable);
    }

    @Test
    @DisplayName("[API-203] 본인이 작성한 댓글을 정상적으로 수정한다")
    void updateComment_success() {
        // given
        Long loginMemberId = 31L;
        Long commentId = 6L;

        CommentDto.UpdateRequest request = new CommentDto.UpdateRequest("댓글 수정 테스트");

        Comment comment = mock(Comment.class);
        given(commentRepository.findByIdAndDeletedYn(commentId, "N")).willReturn(Optional.of(comment));
        given(comment.isWrittenBy(loginMemberId)).willReturn(true);

        // when
        commentService.updateComment(loginMemberId, commentId, request);

        // then
        then(comment).should().update("댓글 수정 테스트");
    }

    @Test
    @DisplayName("[API-203] 다른 회원의 댓글을 수정하면 403 FORBIDDEN 예외가 발생한다")
    void updateComment_notOwner_throwsException() {
        // given
        Long loginMemberId = 31L;
        Long commentId = 6L;

        CommentDto.UpdateRequest request = new CommentDto.UpdateRequest("댓글 수정 테스트");

        Comment comment = mock(Comment.class);
        given(commentRepository.findByIdAndDeletedYn(commentId, "N")).willReturn(Optional.of(comment));
        given(comment.isWrittenBy(loginMemberId)).willReturn(false);

        // when & then
        assertThatThrownBy(() -> commentService.updateComment(loginMemberId, commentId, request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FORBIDDEN);

        then(comment).should(never()).update(any());
    }

    @Test
    @DisplayName("[API-203] 존재하지 않는 댓글이면 404 COMMENT_NOT_FOUND 예외가 발생한다")
    void updateComment_notFound_throwsException() {
        // given
        Long loginMemberId = 31L;
        Long commentId = 6L;

        CommentDto.UpdateRequest request = new CommentDto.UpdateRequest("댓글 수정 테스트");

        given(commentRepository.findByIdAndDeletedYn(commentId, "N")).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> commentService.updateComment(loginMemberId, commentId, request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.COMMENT_NOT_FOUND);
    }

    @Test
    @DisplayName("[API-203] HTML 태그 제거 후 내용이 비어 있으면 INVALID_INPUT 예외가 발생한다")
    void updateComment_blankAfterCleaning_throwsException() {
        // given
        Long loginMemberId = 31L;
        Long commentId = 6L;

        CommentDto.UpdateRequest request = new CommentDto.UpdateRequest("<b></b>");

        Comment comment = mock(Comment.class);
        given(commentRepository.findByIdAndDeletedYn(commentId, "N")).willReturn(Optional.of(comment));
        given(comment.isWrittenBy(loginMemberId)).willReturn(true);

        // when & then
        assertThatThrownBy(() -> commentService.updateComment(loginMemberId, commentId, request))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.INVALID_INPUT);

        then(comment).should(never()).update(any());
    }

    @Test
    @DisplayName("[API-203] 댓글 수정 시 HTML 태그를 제거하고 수정한다")
    void updateComment_htmlContent_removesHtmlTags() {
        // given
        Long loginMemberId = 31L;
        Long commentId = 6L;

        CommentDto.UpdateRequest request = new CommentDto.UpdateRequest("<b>테스트</b>");

        Comment comment = mock(Comment.class);
        given(commentRepository.findByIdAndDeletedYn(commentId, "N")).willReturn(Optional.of(comment));
        given(comment.isWrittenBy(loginMemberId)).willReturn(true);

        // when
        commentService.updateComment(loginMemberId, commentId, request);

        // then
        then(comment).should().update("테스트");
    }

    @Test
    @DisplayName("[API-204] 본인 댓글을 삭제하면 소프트 삭제되고 댓글 수가 1 감소한다")
    void deleteComment_success() {
        // given
        Long loginMemberId = 31L;
        Long commentId = 6L;
        Long postId = 1L;

        Comment comment = mock(Comment.class);
        given(commentRepository.findForUpdateByIdAndDeletedYn(commentId, "N"))
                .willReturn(Optional.of(comment));
        given(comment.isWrittenBy(loginMemberId)).willReturn(true);

        Post post = mock(Post.class);
        given(comment.getPost()).willReturn(post);
        given(post.isWrittenBy(loginMemberId)).willReturn(false);
        given(post.getId()).willReturn(postId);

        Member loginMember = mock(Member.class);
        given(memberRepository.findById(loginMemberId)).willReturn(Optional.of(loginMember));
        given(loginMember.getRole()).willReturn(MemberRole.USER);

        // when
        commentService.deleteComment(loginMemberId, commentId);

        // then
        then(comment).should().softDelete();
        then(postRepository).should().decreaseCommentCount(postId);
    }

    @Test
    @DisplayName("[API-204] 게시글 작성자는 자신의 글에 달린 다른 회원의 댓글을 삭제할 수 있다")
    void deleteComment_postOwner_success() {
        // given
        Long loginMemberId = 31L;
        Long commentId = 6L;
        Long postId = 1L;

        Comment comment = mock(Comment.class);
        given(commentRepository.findForUpdateByIdAndDeletedYn(commentId, "N"))
                .willReturn(Optional.of(comment));
        given(comment.isWrittenBy(loginMemberId)).willReturn(false);

        Post post = mock(Post.class);
        given(comment.getPost()).willReturn(post);
        given(post.isWrittenBy(loginMemberId)).willReturn(true);
        given(post.getId()).willReturn(postId);

        Member loginMember = mock(Member.class);
        given(memberRepository.findById(loginMemberId)).willReturn(Optional.of(loginMember));
        given(loginMember.getRole()).willReturn(MemberRole.USER);

        // when
        commentService.deleteComment(loginMemberId, commentId);

        // then
        then(comment).should().softDelete();
        then(postRepository).should().decreaseCommentCount(postId);
    }

    @Test
    @DisplayName("[API-204] 관리자는 다른 회원의 댓글을 삭제할 수 있다")
    void deleteComment_admin_success() {
        // given
        Long loginMemberId = 31L;
        Long commentId = 6L;
        Long postId = 1L;

        Comment comment = mock(Comment.class);
        given(commentRepository.findForUpdateByIdAndDeletedYn(commentId, "N"))
                .willReturn(Optional.of(comment));
        given(comment.isWrittenBy(loginMemberId)).willReturn(false);

        Post post = mock(Post.class);
        given(comment.getPost()).willReturn(post);
        given(post.isWrittenBy(loginMemberId)).willReturn(false);
        given(post.getId()).willReturn(postId);

        Member loginMember = mock(Member.class);
        given(memberRepository.findById(loginMemberId)).willReturn(Optional.of(loginMember));
        given(loginMember.getRole()).willReturn(MemberRole.ADMIN);

        // when
        commentService.deleteComment(loginMemberId, commentId);

        // then
        then(comment).should().softDelete();
        then(postRepository).should().decreaseCommentCount(postId);
    }

    @Test
    @DisplayName("[API-204] 삭제 권한이 없으면 403 FORBIDDEN 예외가 발생한다")
    void deleteComment_notAuthorized_throwsException() {
        // given
        Long loginMemberId = 31L;
        Long commentId = 6L;

        Comment comment = mock(Comment.class);
        given(commentRepository.findForUpdateByIdAndDeletedYn(commentId, "N"))
                .willReturn(Optional.of(comment));
        given(comment.isWrittenBy(loginMemberId)).willReturn(false);

        Post post = mock(Post.class);
        given(comment.getPost()).willReturn(post);
        given(post.isWrittenBy(loginMemberId)).willReturn(false);

        Member loginMember = mock(Member.class);
        given(memberRepository.findById(loginMemberId)).willReturn(Optional.of(loginMember));
        given(loginMember.getRole()).willReturn(MemberRole.USER);

        // when & then
        assertThatThrownBy(() -> commentService.deleteComment(loginMemberId, commentId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FORBIDDEN);

        then(comment).should(never()).softDelete();
        then(postRepository).should(never()).decreaseCommentCount(any());
    }

    @Test
    @DisplayName("[API-204] 존재하지 않는 댓글이면 404 COMMENT_NOT_FOUND 예외가 발생한다")
    void deleteComment_notFound_throwsException() {
        // given
        Long loginMemberId = 31L;
        Long commentId = 6L;

        given(commentRepository.findForUpdateByIdAndDeletedYn(commentId, "N"))
                .willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> commentService.deleteComment(loginMemberId, commentId))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.COMMENT_NOT_FOUND);

        then(postRepository).should(never()).decreaseCommentCount(any());
    }
}
