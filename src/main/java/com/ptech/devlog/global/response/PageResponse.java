package com.ptech.devlog.global.response;

import java.util.List;

import org.springframework.data.domain.Page;

/**
 * 페이징 응답 (API 설계서 2.2)
 * 페이지 번호는 1부터 시작 (Spring Data의 Page는 0부터라서 +1 해서 내려줌)
 */
// hasNext 관련 방어 & 카운트 분리용 팩토리 추가
public record PageResponse<T>(
        List<T> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean hasNext) {

    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(
                page.getContent(),
                page.getNumber() + 1,
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.hasNext());
    }
}