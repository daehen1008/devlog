package com.ptech.devlog.post.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

import com.ptech.devlog.global.entity.BaseCreatedEntity;
import com.ptech.devlog.member.entity.Member;

@Entity
@Table(
    name = "post_view",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_post_view", columnNames = {"post_id", "viewer_key", "view_date"})
    }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PostView extends BaseCreatedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "view_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id", nullable = false, foreignKey = @ForeignKey(name = "fk_post_view_post"))
    private Post post;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", foreignKey = @ForeignKey(name = "fk_post_view_member"))
    private Member member;

    @Column(name = "viewer_key", nullable = false, length = 66)
    private String viewerKey;

    @Column(name = "view_date", nullable = false)
    private LocalDate viewDate;

    @Builder
    public PostView(Post post, Member member, String viewerKey, LocalDate viewDate) {
        this.post = post;
        this.member = member;
        this.viewerKey = viewerKey;
        this.viewDate = viewDate;
    }
}
