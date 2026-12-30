package com.ptech.devlog.comment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.times;

import java.util.List;
import java.util.Optional;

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

import com.ptech.devlog.admin.dto.AdminDto;
import com.ptech.devlog.comment.entity.Comment;
import com.ptech.devlog.comment.repository.CommentRepository;
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.global.response.PageResponse;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.repository.MemberRepository;
import com.ptech.devlog.post.Repository.PostRepository;
import com.ptech.devlog.post.entity.Post;

/**
 * CommentService 단위 테스트 - 관리자 댓글 관리 (API-412, 417)
 * - 댓글 작성(API-202)은 CommentServiceTest 참고
 */
@ExtendWith(MockitoExtension.class)
class AdminCommentServiceTest {

    @Mock CommentRepository commentRepository;
    @Mock PostRepository postRepository;
    @Mock MemberRepository memberRepository;

    @InjectMocks
    CommentService commentService;

    // ===================================================
    // [API-412] 댓글 숨김·해제
    // ===================================================

    @Test
    @DisplayName("[API-412] hidden true로 요청하면 댓글이 숨김 처리된다")
    void changeHidden_true_hidden() {
        Comment comment = comment(5L);
        given(commentRepository.findByIdAndDeletedYn(5L, "N")).willReturn(Optional.of(comment));

        commentService.changeHidden(5L, true);

        assertThat(comment.isHidden()).isTrue();
    }

    @Test
    @DisplayName("[API-412] hidden false로 요청하면 댓글 숨김이 해제된다")
    void changeHidden_false_unhidden() {
        Comment comment = comment(5L);
        comment.hide();
        given(commentRepository.findByIdAndDeletedYn(5L, "N")).willReturn(Optional.of(comment));

        commentService.changeHidden(5L, false);

        assertThat(comment.isHidden()).isFalse();
    }

    @Test
    @DisplayName("[API-412] 없거나 삭제된 댓글이면 404 COMMENT_NOT_FOUND")
    void changeHidden_notFound() {
        given(commentRepository.findByIdAndDeletedYn(5L, "N")).willReturn(Optional.empty());

        assertThatThrownBy(() -> commentService.changeHidden(5L, true))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.COMMENT_NOT_FOUND);
    }

    // ===================================================
    // [API-417] 관리자 댓글 목록
    // ===================================================

    @Test
    @DisplayName("[API-417] 조회 결과를 ContentsCommentItem으로 바꾸고 숨김 여부도 내려준다")
    void getCommentsForAdmin_mapsItems() {
        Comment hidden = comment(5L);
        hidden.hide();
        given(commentRepository.searchForAdmin(isNull(), any(Pageable.class)))
                .willAnswer(inv -> new PageImpl<>(List.of(hidden), inv.getArgument(1), 1));

        PageResponse<AdminDto.ContentsCommentItem> result = commentService.getCommentsForAdmin(null, 1, 10);

        assertThat(result.page()).isEqualTo(1);
        AdminDto.ContentsCommentItem item = result.content().get(0);
        assertThat(item.commentId()).isEqualTo(5L);
        assertThat(item.postId()).isEqualTo(100L);
        assertThat(item.writerUsername()).isEqualTo("user1");
        assertThat(item.hidden()).isTrue();
    }

    @Test
    @DisplayName("[API-417] 화면 1페이지를 JPA 0페이지로 바꾸고, 작성일·ID 최신순으로 정렬한다")
    void getCommentsForAdmin_pageAndSort() {
        givenEmptyResult();

        commentService.getCommentsForAdmin(null, 1, 10);

        Pageable pageable = capturePageable();
        assertThat(pageable.getPageNumber()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(10);
        assertThat(pageable.getSort()).isEqualTo(Sort.by(Sort.Direction.DESC, "createdAt", "id"));
    }

    @Test
    @DisplayName("[API-417] 페이지가 0 이하면 첫 페이지, 크기가 50을 넘으면 50으로 조회한다")
    void getCommentsForAdmin_boundary() {
        givenEmptyResult();

        commentService.getCommentsForAdmin(null, 0, 51);

        Pageable pageable = capturePageable();
        assertThat(pageable.getPageNumber()).isZero();
        assertThat(pageable.getPageSize()).isEqualTo(50);
    }

    @Test
    @DisplayName("[API-417] 검색어는 앞뒤 공백을 빼고, 공백뿐이면 조건 없이(null) 조회한다")
    void getCommentsForAdmin_keyword() {
        givenEmptyResult();

        commentService.getCommentsForAdmin("  스팸  ", 1, 10);
        commentService.getCommentsForAdmin("   ", 1, 10);

        ArgumentCaptor<String> captor = ArgumentCaptor.forClass(String.class);
        then(commentRepository).should(times(2))
                .searchForAdmin(captor.capture(), any(Pageable.class));
        assertThat(captor.getAllValues()).containsExactly("스팸", null);
    }

    // ===================================================
    // 테스트 데이터
    // ===================================================

    private void givenEmptyResult() {
        Page<Comment> empty = Page.empty(PageRequest.of(0, 10));
        given(commentRepository.searchForAdmin(any(), any(Pageable.class))).willReturn(empty);
    }

    private Pageable capturePageable() {
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        then(commentRepository).should().searchForAdmin(any(), captor.capture());
        return captor.getValue();
    }

    private Comment comment(Long id) {
        Member writer = Member.builder()
                .email("user1@test.com")
                .password("encoded-password")
                .username("user1")
                .nickname("유저1")
                .build();
        ReflectionTestUtils.setField(writer, "id", 31L);

        Post post = Post.builder().writer(writer).title("제목").content("본문").build();
        ReflectionTestUtils.setField(post, "id", 100L);

        Comment comment = new Comment(post, writer, null, "댓글 내용");
        ReflectionTestUtils.setField(comment, "id", id);
        return comment;
    }
}
