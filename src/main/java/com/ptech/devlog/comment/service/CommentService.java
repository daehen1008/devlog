package com.ptech.devlog.comment.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ptech.devlog.comment.dto.CommentDto;
import com.ptech.devlog.comment.entity.Comment;
import com.ptech.devlog.comment.repository.CommentRepository;
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.global.util.HtmlCleaner;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.repository.MemberRepository;
import com.ptech.devlog.post.Repository.PostRepository;
import com.ptech.devlog.post.entity.Post;
import com.ptech.devlog.post.entity.PostStatus;

import lombok.RequiredArgsConstructor;

/**
 * 댓글 목록·작성·수정·삭제 (API-201 ~ 204) + 관리자 댓글 숨김 (API-412)
 * - 대댓글은 1단계까지만 (대댓글의 답글 → REPLY_DEPTH_EXCEEDED)
 *
 * 조회 메서드는 클래스 기본값(readOnly = true)을 따르고,
 * 저장·수정·삭제 메서드에는 @Transactional을 따로 붙인다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CommentService {

    private final CommentRepository commentRepository;
    private final PostRepository postRepository;
    private final MemberRepository memberRepository;

    @Transactional
    public CommentDto.CreateResponse createComment(Long loginMemberId, Long postId, CommentDto.CreateRequest request) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));

        if (post.getStatus() != PostStatus.PUBLISHED || post.isHidden()) {
            throw new BusinessException(ErrorCode.POST_NOT_FOUND);
        }

        Member writer = memberRepository.findById(loginMemberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));

        Long parentId = request.parentId();
        Comment parent = null;

        if (parentId != null) {
            parent = commentRepository.findById(parentId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.COMMENT_NOT_FOUND));

            if (parent.getParent() != null) {
                throw new BusinessException(ErrorCode.REPLY_DEPTH_EXCEEDED);
            }

            if (!parent.getPost().getId().equals(post.getId())) {
                throw new BusinessException(ErrorCode.INVALID_INPUT);
            }
        }

        String content = HtmlCleaner.clean(request.content());

        if (content.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        Comment comment = new Comment(post, writer, parent, content);
        Comment savedComment = commentRepository.save(comment);

        int updatedRows = postRepository.increaseCommentCount(postId);
        if (updatedRows == 0) {
            throw new BusinessException(ErrorCode.POST_NOT_FOUND);
        }

        return new CommentDto.CreateResponse(savedComment.getId());
    }
}
