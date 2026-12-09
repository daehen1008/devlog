package com.ptech.devlog.post.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

import com.ptech.devlog.global.entity.BaseTimeEntity;
import com.ptech.devlog.member.entity.Member;

import com.ptech.devlog.category.entity.Category;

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
        // [수정] 처음부터 발행으로 만들면 published_at도 같이 채움
        if (status == PostStatus.PUBLISHED) {
            publish();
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

    /** 발행 (최초 발행 시각은 한 번만 기록) */
    public void publish() {
        this.status = PostStatus.PUBLISHED;
        if (this.publishedAt == null) {
            this.publishedAt = LocalDateTime.now();
        }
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

    /** 삭제 (soft delete) */
    public void softDelete() {
        if (this.deletedAt == null) {
            this.deletedAt = LocalDateTime.now();
        }
    }

    public boolean isDeleted() {
        return this.deletedAt != null;
    }

    public boolean isWrittenBy(Long memberId) {
        return this.writer.getId().equals(memberId);
    }
}
