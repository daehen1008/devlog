package com.ptech.devlog.category.entity;

import com.ptech.devlog.global.entity.BaseTimeEntity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "category")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Category extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "category_id")
    private Long id;

    @Column(name = "name", nullable = false, unique = true, length = 30)
    private String name;

    @Column(name = "slug", nullable = false, unique = true, length = 30)
    private String slug;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    @Column(name = "use_yn", nullable = false, columnDefinition = "CHAR(1)")
    private String useYn = "Y";

    @Builder
    public Category(String name, String slug, Integer sortOrder, String useYn) {
        this.name = name;
        this.slug = slug;
        if (sortOrder != null) this.sortOrder = sortOrder;
        if (useYn != null) this.useYn = useYn;
    }

    // ===== [추가] 도메인 메서드 =====

    /** 카테고리 수정 (관리자) */
    public void update(String name, String slug, Integer sortOrder) {
        this.name = name;
        this.slug = slug;
        if (sortOrder != null) this.sortOrder = sortOrder;
    }

    /** 사용 */
    public void enable() {
        this.useYn = "Y";
    }

    public boolean isUsed() {
        return "Y".equals(this.useYn);
    }

    /** 미사용 (글이 달려 있을 수 있으니 삭제 대신 이걸 사용) */
    public void disable() {
        this.useYn = "N";
    }
}
