package com.ptech.devlog.like.entity;

import com.ptech.devlog.global.entity.BaseCreatedEntity;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.post.entity.Post;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "post_like",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_post_like", columnNames = {"post_id", "member_id"})
    }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PostLike extends BaseCreatedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "like_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id", nullable = false, foreignKey = @ForeignKey(name = "fk_post_like_post"))
    private Post post;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false, foreignKey = @ForeignKey(name = "fk_post_like_member"))
    private Member member;

    @Builder
    public PostLike(Post post, Member member) {
        this.post = post;
        this.member = member;
    }
}
