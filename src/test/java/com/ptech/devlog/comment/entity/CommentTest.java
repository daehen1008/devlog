package com.ptech.devlog.comment.entity;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.post.entity.Post;

class CommentTest {

    @Test
    @DisplayName("[API-202] 대댓글에 답글을 달면 예외가 발생한다")
    void create_replyToReply_throwsException() {
        // given
        Post post = mock(Post.class);
        Member writer = mock(Member.class);
        given(post.getId()).willReturn(1L);

        Comment comment = new Comment(post, writer, null, "일반 댓글");
        Comment reply = new Comment(post, writer, comment, "대댓글");

        // when & then
        assertThatThrownBy(() -> new Comment(post, writer, reply, "대대댓글"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("[API-202] 부모 댓글이 다른 글의 댓글이면 예외가 발생한다")
    void create_differentPost_throwsException() {
        // given
        Post post1 = mock(Post.class);
        Post post2 = mock(Post.class);
        Member writer = mock(Member.class);
        given(post1.getId()).willReturn(1L);
        given(post2.getId()).willReturn(2L);

        Comment comment = new Comment(post1, writer, null, "일반 댓글");

        // when & then
        assertThatThrownBy(() -> new Comment(post2, writer, comment, "대댓글"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
