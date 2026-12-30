package com.ptech.devlog.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.member.dto.BlogDto;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.repository.MemberRepository;
import com.ptech.devlog.post.Repository.PostRepository;
import com.ptech.devlog.post.entity.Post;
import com.ptech.devlog.post.entity.PostStatus;
import com.ptech.devlog.tag.entity.PostTag;
import com.ptech.devlog.tag.entity.Tag;
import com.ptech.devlog.tag.repository.PostTagRepository;

/**
 * BlogService 단위 테스트 - 블로그 정보 (API-021)
 * - 블로그 주인 정보 + 공개 글 수 + 태그별 글 수
 */
@ExtendWith(MockitoExtension.class)
class BlogServiceTest {

    @Mock MemberRepository memberRepository;
    @Mock PostRepository postRepository;
    @Mock PostTagRepository postTagRepository;

    @InjectMocks
    BlogService blogService;

    @Test
    @DisplayName("[API-021] 블로그 주인의 프로필과 삭제·숨김을 뺀 글 수, 태그별 글 수를 돌려준다")
    void getBlog_success() {
        // given
        Member owner = member(1L, "writer1");
        givenMembersFound(owner);

        Post post1 = post(10L, owner);
        Post post2 = post(11L, owner);
        given(postRepository.findAllByWriterIdAndStatusNotAndHiddenYnNot(1L, PostStatus.DELETED, "Y"))
                .willReturn(List.of(post1, post2));

        Tag spring = Tag.builder().name("spring").build();
        Tag jpa = Tag.builder().name("jpa").build();
        given(postTagRepository.findAllByPostIdIn(List.of(10L, 11L))).willReturn(List.of(
                postTag(post1, spring),
                postTag(post2, spring),
                postTag(post2, jpa)));

        // when
        BlogDto.BlogInfoResponse result = blogService.getBlog("writer1");

        // then
        assertThat(result.username()).isEqualTo("writer1");
        assertThat(result.nickname()).isEqualTo("writer1닉네임");
        assertThat(result.postCount()).isEqualTo(2);
        assertThat(result.tags()).containsExactly(
                new BlogDto.TagCount("spring", 2),
                new BlogDto.TagCount("jpa", 1));
    }

    @Test
    @DisplayName("[API-021] 글이 없으면 글 수 0, 태그는 빈 목록이고 태그는 조회하지 않는다")
    void getBlog_noPosts() {
        givenMembersFound(member(1L, "writer1"));
        given(postRepository.findAllByWriterIdAndStatusNotAndHiddenYnNot(1L, PostStatus.DELETED, "Y"))
                .willReturn(List.of());

        BlogDto.BlogInfoResponse result = blogService.getBlog("writer1");

        assertThat(result.postCount()).isZero();
        assertThat(result.tags()).isEmpty();
        then(postTagRepository).shouldHaveNoInteractions();
    }

    @Test
    @DisplayName("[API-021] 아이디가 정확히 같은 회원만 찾는다 (writer1로 검색해도 writer10은 아님)")
    void getBlog_exactUsernameOnly() {
        // 검색 쿼리는 부분 일치라 writer10도 같이 나올 수 있음
        givenMembersFound(member(10L, "writer10"), member(1L, "writer1"));
        given(postRepository.findAllByWriterIdAndStatusNotAndHiddenYnNot(1L, PostStatus.DELETED, "Y"))
                .willReturn(List.of());

        BlogDto.BlogInfoResponse result = blogService.getBlog("writer1");

        assertThat(result.username()).isEqualTo("writer1");
    }

    @Test
    @DisplayName("[API-021] 없는 아이디면 404 MEMBER_NOT_FOUND")
    void getBlog_memberNotFound() {
        givenMembersFound();

        assertThatThrownBy(() -> blogService.getBlog("nobody"))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.MEMBER_NOT_FOUND);
        then(postRepository).shouldHaveNoInteractions();
    }

    // ===================================================
    // 테스트 데이터
    // ===================================================

    private void givenMembersFound(Member... members) {
        given(memberRepository.searchForAdmin(any(), isNull(), isNull(), any(Pageable.class)))
                .willReturn(new PageImpl<>(List.of(members)));
    }

    private Member member(Long id, String username) {
        Member member = Member.builder()
                .email(username + "@test.com")
                .password("encoded-password")
                .username(username)
                .nickname(username + "닉네임")
                .bio("소개글")
                .build();
        ReflectionTestUtils.setField(member, "id", id);
        return member;
    }

    private Post post(Long id, Member writer) {
        Post post = Post.builder().writer(writer).title("제목").content("본문").build();
        ReflectionTestUtils.setField(post, "id", id);
        return post;
    }

    private PostTag postTag(Post post, Tag tag) {
        return PostTag.builder().post(post).tag(tag).build();
    }
}
