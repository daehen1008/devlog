package com.ptech.devlog.category.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;

/**
 * 카테고리 목록 (API-301) + 관리자 카테고리 관리 (API-406 ~ 408, 414)
 *
 * 조회 메서드는 클래스 기본값(readOnly = true)을 따르고,
 * 저장·수정·삭제 메서드에는 @Transactional을 따로 붙인다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    // TODO: Repository 주입 후 컨트롤러의 TODO에 적힌 메서드를 구현

}
