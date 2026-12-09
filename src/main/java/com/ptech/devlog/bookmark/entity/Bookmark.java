package com.ptech.devlog.bookmark.entity;

import com.ptech.devlog.global.entity.BaseCreatedEntity;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.post.entity.Post;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "bookmark",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_bookmark", columnNames = {"post_id", "member_id"})
    }
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Bookmark extends BaseCreatedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "bookmark_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id", nullable = false, foreignKey = @ForeignKey(name = "fk_bookmark_post"))
    private Post post;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false, foreignKey = @ForeignKey(name = "fk_bookmark_member"))
    private Member member;

    @Builder
    public Bookmark(Post post, Member member) {
        this.post = post;
        this.member = member;
    }
}
