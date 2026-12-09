package com.ptech.devlog.tag.entity;

import com.ptech.devlog.global.entity.BaseCreatedEntity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "tag")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Tag extends BaseCreatedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "tag_id")
    private Long id;

    // MySQL 기본 콜레이션은 대소문자 구분 X -> "Java"와 "java"는 같은 태그로 취급됨
    // 저장 전 TagRepository.findByName()으로 먼저 조회 후 없을 때만 생성할 것
    @Column(name = "name", nullable = false, unique = true, length = 30)
    private String name;

    @Builder
    public Tag(String name) {
        // [수정] 앞뒤 공백 제거
        this.name = name == null ? null : name.trim();
    }
}
