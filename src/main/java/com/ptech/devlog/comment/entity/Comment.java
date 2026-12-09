package com.ptech.devlog.comment.entity;

import com.ptech.devlog.global.entity.BaseTimeEntity;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.post.entity.Post;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "comment")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Comment extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "comment_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id", nullable = false, foreignKey = @ForeignKey(name = "fk_comment_post"))
    private Post post;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "writer_id", nullable = false, foreignKey = @ForeignKey(name = "fk_comment_writer"))
    private Member writer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id", foreignKey = @ForeignKey(name = "fk_comment_parent"))
    private Comment parent;

    @Column(name = "content", nullable = false, length = 1000)
    private String content;

    @Column(name = "deleted_yn", nullable = false, columnDefinition = "CHAR(1)")
    private String deletedYn = "N";

    @Column(name = "hidden_yn", nullable = false, columnDefinition = "CHAR(1)")
    private String hiddenYn = "N";

    @Builder
    public Comment(Post post, Member writer, Comment parent, String content) {
        // [추가] 대댓글은 1단계까지만, 부모와 같은 게시글이어야 함
        if (parent != null) {
            if (parent.getParent() != null) {
                throw new IllegalArgumentException("대댓글에는 답글을 달 수 없습니다.");
            }
            if (!parent.getPost().getId().equals(post.getId())) {
                throw new IllegalArgumentException("부모 댓글과 게시글이 다릅니다.");
            }
        }
        this.post = post;
        this.writer = writer;
        this.parent = parent;
        this.content = content;
    }

    // ===== [추가] 도메인 메서드 =====

    /** 댓글 수정 */
    public void update(String content) {
        if (isDeleted()) {
            throw new IllegalStateException("삭제된 댓글은 수정할 수 없습니다.");
        }
        this.content = content;
    }

    /** 삭제 (soft delete) - 화면에서는 "삭제된 댓글입니다"로 표시 */
    public void softDelete() {
        this.deletedYn = "Y";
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

    public boolean isDeleted() {
        return "Y".equals(this.deletedYn);
    }

    public boolean isWrittenBy(Long memberId) {
        return this.writer.getId().equals(memberId);
    }
}
