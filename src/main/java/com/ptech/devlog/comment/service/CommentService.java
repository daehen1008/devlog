package com.ptech.devlog.comment.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ptech.devlog.admin.dto.AdminDto;
import com.ptech.devlog.comment.dto.CommentDto;
import com.ptech.devlog.comment.entity.Comment;
import com.ptech.devlog.comment.repository.CommentRepository;
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;
import com.ptech.devlog.global.response.PageResponse;
import com.ptech.devlog.global.util.HtmlCleaner;
import com.ptech.devlog.member.dto.WriterResponse;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberRole;
import com.ptech.devlog.member.repository.MemberRepository;
import com.ptech.devlog.post.Repository.PostRepository;
import com.ptech.devlog.post.entity.Post;
import com.ptech.devlog.post.entity.PostStatus;

import lombok.RequiredArgsConstructor;

/**
 * 댓글 목록·작성·수정·삭제 (API-201 ~ 204) + 관리자 댓글 숨김·목록 (API-412, 417)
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

    /** [API-417] 관리자 댓글 목록 - 작성일 최신순, 삭제된 댓글 제외, 숨김 댓글 포함 */
    public PageResponse<AdminDto.ContentsCommentItem> getCommentsForAdmin(String keyword, int page, int size) {
        String kw = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        Pageable pageable = PageRequest.of(
                Math.max(page, 1) - 1,                    // 화면은 1부터, JPA는 0부터
                Math.min(Math.max(size, 1), 50),          // 최대 50개
                Sort.by(Sort.Direction.DESC, "createdAt", "id"));

        Page<Comment> result = commentRepository.searchForAdmin(kw, pageable);
        return PageResponse.from(result.map(AdminDto.ContentsCommentItem::from));
    }

    /** [API-412] 관리자 댓글 숨김·해제 (권한은 SecurityConfig의 /api/admin/** 에서 확인) */
    @Transactional
    public void changeHidden(Long commentId, boolean hidden) {
        Comment comment = commentRepository.findByIdAndDeletedYn(commentId, "N")
                .orElseThrow(() -> new BusinessException(ErrorCode.COMMENT_NOT_FOUND));

        if (hidden) {
            comment.hide();
        } else {
            comment.unhide();
        }
    }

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
            parent = commentRepository.findForUpdateByIdAndDeletedYn(parentId, "N")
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

        // 동시 작성 시 잠금 전환으로 인한 교착을 줄이기 위해 게시글을 먼저 갱신한다.
        int updatedRows = postRepository.increaseCommentCount(postId);
        if (updatedRows == 0) {
            throw new BusinessException(ErrorCode.POST_NOT_FOUND);
        }

        Comment savedComment = commentRepository.save(comment);

        return new CommentDto.CreateResponse(savedComment.getId());
    }

    /** [API-203] 댓글 수정 - 삭제되지 않은 댓글은 작성자만 수정할 수 있다. */
    @Transactional
    public void updateComment(Long loginMemberId, Long commentId, CommentDto.UpdateRequest request) {
        Comment comment = commentRepository.findByIdAndDeletedYn(commentId, "N")
                .orElseThrow(() -> new BusinessException(ErrorCode.COMMENT_NOT_FOUND));

        if (!comment.isWrittenBy(loginMemberId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        // HTML 태그를 제거한 뒤에도 내용이 남아 있어야 한다.
        String content = HtmlCleaner.clean(request.content());
        if (content.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        comment.update(content);
    }

    /** [API-204] 댓글 작성자, 게시글 작성자 또는 관리자가 댓글을 삭제할 수 있다. */
    @Transactional
    public void deleteComment(Long loginMemberId, Long commentId) {
        Comment comment = commentRepository.findForUpdateByIdAndDeletedYn(commentId, "N")
                .orElseThrow(() -> new BusinessException(ErrorCode.COMMENT_NOT_FOUND));

        boolean isCommentOwner = comment.isWrittenBy(loginMemberId);
        boolean isPostOwner = comment.getPost().isWrittenBy(loginMemberId);

        Member loginMember = memberRepository.findById(loginMemberId)
                .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
        boolean isAdmin = loginMember.getRole() == MemberRole.ADMIN;

        boolean canDelete = isCommentOwner || isPostOwner || isAdmin;
        if (!canDelete) {
            throw new BusinessException(ErrorCode.FORBIDDEN);
        }

        // 대댓글은 그대로 두고 삭제한 댓글 한 건만 게시글의 댓글 수에서 제외한다.
        comment.softDelete();
        Long postId = comment.getPost().getId();
        postRepository.decreaseCommentCount(postId);
    }

    /**
     * [API-201] 댓글 목록 조회
     * - 일반 댓글을 기준으로 페이징한 후 대댓글을 일괄 조회
     * - 부모 댓글별로 대댓글을 분류하여 응답 DTO에 포함
     */
    public PageResponse<CommentDto.CommentResponse> getComments(Long postId, Long loginMemberId, int page, int size) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new BusinessException(ErrorCode.POST_NOT_FOUND));

        if (post.getStatus() != PostStatus.PUBLISHED || post.isHidden()) {
            throw new BusinessException(ErrorCode.POST_NOT_FOUND);
        }

        Pageable pageable = PageRequest.of(
                Math.max(page, 1) - 1,                    // API는 1부터, PageRequest는 0부터 시작한다.
                Math.min(Math.max(size, 1), 50),
                Sort.by(Sort.Direction.ASC, "createdAt", "id"));

        Page<Comment> rootComments = commentRepository.findRootCommentsByPostId(postId, pageable);

        List<Long> parentIds = new ArrayList<>();
        for (Comment comment : rootComments.getContent()) {
            Long commentId = comment.getId();
            parentIds.add(commentId);
        }

        List<Comment> replies = new ArrayList<>();
        if (!parentIds.isEmpty()) {
            replies = commentRepository.findRepliesByParentIds(parentIds);
        }

        // 각 부모 댓글 안에서 대댓글의 등록 순서를 유지한다.
        Map<Long, List<Comment>> replyMap = new HashMap<>();
        for (Comment reply : replies) {
            Long parentId = reply.getParent().getId();

            if (!replyMap.containsKey(parentId)) {
                replyMap.put(parentId, new ArrayList<>());
            }
            replyMap.get(parentId).add(reply);
        }

        boolean isPostOwner = (loginMemberId != null)
                && post.isWrittenBy(loginMemberId);

        boolean isAdmin = false;

        if (loginMemberId != null) {
            Member loginMember = memberRepository.findById(loginMemberId)
                    .orElseThrow(() -> new BusinessException(ErrorCode.MEMBER_NOT_FOUND));
            isAdmin = loginMember.getRole() == MemberRole.ADMIN;
        }

        // 게시글 작성자와 관리자는 다른 회원의 댓글도 삭제할 수 있다.
        boolean isPostOwnerOrAdmin = isPostOwner || isAdmin;

        Page<CommentDto.CommentResponse> result = rootComments.map(comment -> {
            List<Comment> childComments = replyMap.getOrDefault(comment.getId(), List.of());
            List<CommentDto.CommentResponse> replyResponses = new ArrayList<>();

            // 대댓글은 한 단계까지만 허용하므로 하위 대댓글 목록은 비워 둔다.
            for (Comment reply : childComments) {
                CommentDto.CommentResponse replyResponse = toCommentResponse(
                        reply,
                        loginMemberId,
                        isPostOwnerOrAdmin,
                        List.of()
                );
                replyResponses.add(replyResponse);
            }

            return toCommentResponse(
                    comment,
                    loginMemberId,
                    isPostOwnerOrAdmin,
                    replyResponses
            );
        });

        return PageResponse.from(result);
    }

    private CommentDto.CommentResponse toCommentResponse(
            Comment comment,
            Long loginMemberId,
            boolean isPostOwnerOrAdmin,
            List<CommentDto.CommentResponse> replies) {
        boolean deleted = comment.isDeleted();

        // 삭제와 숨김이 겹치면 삭제 문구를 우선한다.
        String content;
        if (deleted) {
            content = "삭제된 댓글입니다.";
        } else if (comment.isHidden()) {
            content = "관리자에 의해 숨겨진 댓글입니다.";
        } else {
            content = comment.getContent();
        }

        boolean isOwner = (loginMemberId != null)
                && comment.isWrittenBy(loginMemberId);
        boolean canDelete = !deleted && (isOwner || isPostOwnerOrAdmin);

        // 삭제된 댓글은 작성자 정보를 노출하지 않는다.
        WriterResponse writer = null;
        if (!deleted) {
            Member member = comment.getWriter();

            writer = new WriterResponse(
                    member.getUsername(),
                    member.getNickname(),
                    member.getProfileImageUrl()
            );
        }

        return new CommentDto.CommentResponse(
                comment.getId(),
                content,
                writer,
                deleted,
                isOwner,
                canDelete,
                comment.getCreatedAt(),
                replies
        );
    }
}
