package com.ptech.devlog.tag.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

/**
 * 태그 저장·조회 (글 작성·수정, 피드 태그 필터에서 사용)
 * v1.2에서 인기 태그(API-302)는 제외
 * - 태그는 저장할 때 소문자·공백 제거 (JPA → jpa, Spring Boot → springboot)
 *
 * 조회 메서드는 클래스 기본값(readOnly = true)을 따르고,
 * 저장·수정·삭제 메서드에는 @Transactional을 따로 붙인다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TagService {

    // TODO: Repository 주입 후 컨트롤러의 TODO에 적힌 메서드를 구현

}
