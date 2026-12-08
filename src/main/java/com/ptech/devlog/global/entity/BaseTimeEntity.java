package com.ptech.devlog.global.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/** 공통 시간 컬럼: 상속받은 엔티티에 created_at, updated_at 추가 */
@Getter
@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
public abstract class BaseTimeEntity {

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;   // 등록일시 (처음 저장 시 자동)

    @LastModifiedDate
    private LocalDateTime updatedAt;   // 수정일시 (수정할 때마다 자동)
}