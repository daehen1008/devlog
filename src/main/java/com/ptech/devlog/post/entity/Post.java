package com.ptech.devlog.post.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

import com.ptech.devlog.global.entity.BaseTimeEntity;
import com.ptech.devlog.member.entity.Member;

import com.ptech.devlog.category.entity.Category;
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;

@Entity
@Table(name = "post")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Post extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "post_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "writer_id", nullable = false, foreignKey = @ForeignKey(name = "fk_post_writer"))
    private Member writer;

    // 임시저장(DRAFT) 단계에서는 카테고리 미지정 허용
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id", foreignKey = @ForeignKey(name = "fk_post_category"))
    private Category category;

    @Column(name = "title", nullable = false, length = 100)
    private String title;

    @Lob
    @Column(name = "content", columnDefinition = "LONGTEXT")
    private String content;

    @Column(name = "summary", length = 150)
    private String summary;

    @Column(name = "thumbnail_url", length = 500)
    private String thumbnailUrl;

    // [수정] String -> Enum
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private PostStatus status = PostStatus.DRAFT;

    @Column(name = "hidden_yn", nullable = false, columnDefinition = "CHAR(1)")
    private String hiddenYn = "N";

    // ※ 카운트 컬럼은 엔티티에서 +1 하지 말고 PostRepository의 update 쿼리로 증감할 것 (동시성)
    @Column(name = "view_cnt", nullable = false)
    private Integer viewCnt = 0;

    @Column(name = "like_cnt", nullable = false)
    private Integer likeCnt = 0;

    @Column(name = "comment_cnt", nullable = false)
    private Integer commentCnt = 0;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @Builder
    public Post(Member writer, Category category, String title, String content, String summary, String thumbnailUrl, PostStatus status) {
        this.writer = writer;
        this.category = category;
        this.title = title;
        this.content = content;
        this.summary = summary;
        this.thumbnailUrl = thumbnailUrl;
        // 작성할 때는 DRAFT 또는 PUBLISHED만 가능 (API-103)
        // 처음부터 발행이면 상태 전환 규칙을 거쳐 published_at도 같이 채움
        if (status == PostStatus.PUBLISHED) {
            changeStatus(PostStatus.PUBLISHED);
        } else if (status != null && status != PostStatus.DRAFT) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    // ===== [추가] 도메인 메서드 =====

    /** 글 수정 */
    public void update(Category category, String title, String content, String summary, String thumbnailUrl) {
        this.category = category;
        this.title = title;
        this.content = content;
        this.summary = summary;
        this.thumbnailUrl = thumbnailUrl;
    }

    /**
     * 글 상태 변경 (API-105) - 전환 규칙은 PostStatus.canChangeTo (요구사항 4.2)
     * - 규칙 위반: 409 INVALID_POST_STATUS_TRANSITION
     * - 발행할 때 본문·카테고리가 비어 있으면: 400 INVALID_INPUT
     * - 다시 공개해도 최초 발행일은 유지
     * - 삭제(DELETED)로 바꾸면 deleted_at 기록
     */
    public void changeStatus(PostStatus next) {
        if (!this.status.canChangeTo(next)) {
            throw new BusinessException(ErrorCode.INVALID_POST_STATUS_TRANSITION);
        }
        if (next == PostStatus.PUBLISHED
                && (this.content == null || this.content.isBlank() || this.category == null)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
        if (next == PostStatus.PUBLISHED && this.publishedAt == null) {
            this.publishedAt = LocalDateTime.now();
        }
        if (next == PostStatus.DELETED) {
            this.deletedAt = LocalDateTime.now();
        }
        this.status = next;
    }

    /** 관리자 숨김 (신고 처리 등) */
    public void hide() {
        this.hiddenYn = "Y";
    }

    /** 숨김 해제 */
    public void unhide() {
        this.hiddenYn = "N";
    }

    public boolean isHidden() {
        return "Y".equals(this.hiddenYn);
    }

    /** 삭제 (API-106, 소프트 삭제) - 상태 DELETED + deleted_at 기록 */
    public void softDelete() {
        changeStatus(PostStatus.DELETED);
    }

    public boolean isDeleted() {
        return this.status == PostStatus.DELETED;
    }

    public boolean isWrittenBy(Long memberId) {
        return this.writer.getId().equals(memberId);
    }
}
