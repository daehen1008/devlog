package com.ptech.devlog.reaction.service;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

import lombok.RequiredArgsConstructor;

/**
 * 좋아요·북마크 (API-107 ~ 110)
 * - 중복 요청은 UNIQUE 제약 위반을 잡아 409로 변환
 * - LIKE_CNT는 UPDATE ... SET LIKE_CNT = LIKE_CNT + 1 로 증가
 *
 * 조회 메서드는 클래스 기본값(readOnly = true)을 따르고,
 * 저장·수정·삭제 메서드에는 @Transactional을 따로 붙인다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReactionService {
    private final PostLikeRepository postLikeRepository;
    private final PostRepository postRepository;
    private final MemberRepository memberRepository;
    private final BookmarkRepository bookmarkRepository;

    @Transactional
    public ReactionDto.LikeResponse like(Long loginMemberId, Long postId){
        Post post = postRepository.findById(postId).orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));

        if (post.getStatus() != PostStatus.PUBLISHED || post.isHidden())	{
            throw new BusinessException(ErrorCode.POST_NOT_FOUND);
        }

        boolean alreadyLiked = postLikeRepository.existsByPost_IdAndMember_Id(postId, loginMemberId);
        if (alreadyLiked) {
            throw new BusinessException(ErrorCode.ALREADY_LIKED);
        }

        Member member = memberRepository.findById(loginMemberId).orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        PostLike postLike = new PostLike(post, member);

        // 동시 요청의 교착 상태를 줄이기 위해 좋아요를 저장하기 전에 게시글 행을 먼저 잠근다.
        int updatedRows = postRepository.increaseLikeCount(postId);
        if (updatedRows == 0) {
            throw new BusinessException(ErrorCode.POST_NOT_FOUND);
        }

        // 중복 검사를 동시에 통과한 요청은 DB의 UNIQUE 제약으로 구분한다.
        try {
            postLikeRepository.saveAndFlush(postLike);
        } catch (DataIntegrityViolationException e) {
            if (isDuplicateLike(e)) {
                throw new BusinessException(ErrorCode.ALREADY_LIKED);
            }
            throw e;
        }

        int likeCount = postRepository.findLikeCountById(postId);

        return new ReactionDto.LikeResponse(true, likeCount);
    }

    private boolean isDuplicateLike(DataIntegrityViolationException e) {
        Throwable cause = e;

        while (cause != null) {
            if (cause instanceof ConstraintViolationException violation) {
                String name = violation.getConstraintName();

                return name != null
                    && (name.equals("uk_post_like")
                        || name.endsWith(".uk_post_like"));
            }
            cause = cause.getCause();
        }

        return false;
    }

    @Transactional
    public ReactionDto.LikeResponse unlike(Long loginMemberId, Long postId) {
        PostLike postLike = postLikeRepository.findByPost_IdAndMember_Id(postId, loginMemberId).orElseThrow(() -> new BusinessException(ErrorCode.LIKE_NOT_FOUND));

        postLikeRepository.delete(postLike);

        int updatedRows = postRepository.decreaseLikeCount(postId);
        if (updatedRows == 0) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR);
        }

        int likeCount = postRepository.findLikeCountById(postId);

        return new ReactionDto.LikeResponse(false, likeCount);
    }

    @Transactional
    public ReactionDto.BookmarkResponse bookmark(Long loginMemberId, Long postId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));

        if (post.getStatus() != PostStatus.PUBLISHED || post.isHidden()) {
            throw new BusinessException(ErrorCode.POST_NOT_FOUND);
        }

        boolean alreadyBookmark = bookmarkRepository.existsByPost_IdAndMember_Id(postId, loginMemberId);
        if (alreadyBookmark) {
            throw new BusinessException(ErrorCode.ALREADY_BOOKMARKED);
        }

        Member member = memberRepository.findById(loginMemberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        Bookmark bookmark = new Bookmark(post, member);

        try {
            bookmarkRepository.saveAndFlush(bookmark);
        } catch (DataIntegrityViolationException e) {
            if (isDuplicateBookmark(e)) {
                throw new BusinessException(ErrorCode.ALREADY_BOOKMARKED);
            }
            throw e;
        }

        return new ReactionDto.BookmarkResponse(true);
    }

    private boolean isDuplicateBookmark(DataIntegrityViolationException e) {
        Throwable cause = e;

        while (cause != null) {
            if (cause instanceof ConstraintViolationException violation) {
                String name = violation.getConstraintName();

                return name != null
                    && (name.equals("uk_bookmark")
                        || name.endsWith(".uk_bookmark"));
            }
            cause = cause.getCause();
        }

        return false;
    }

    @Transactional
    public ReactionDto.BookmarkResponse unbookmark(Long loginMemberId, Long postId) {
        Bookmark bookmark = bookmarkRepository.findByPost_IdAndMember_Id(postId, loginMemberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.BOOKMARK_NOT_FOUND));

        bookmarkRepository.delete(bookmark);

        return new ReactionDto.BookmarkResponse(false);
    }
}
