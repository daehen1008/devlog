package com.ptech.devlog.tag.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.ptech.devlog.global.response.ApiResponse;
import com.ptech.devlog.tag.dto.TagDto;
import com.ptech.devlog.tag.service.TagService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

/**
 * 태그 API: 인기 태그 (API-302)
 * 응답은 모두 ApiResponse(success, code, message, data) 형식
 *
 * 구현 방법: 각 메서드의 TODO 줄처럼 서비스 메서드를 만들고 호출 결과를 ApiResponse.ok(...)에 담는다.
 */
@Tag(name = "태그", description = "인기 태그 (API-302)")
@RestController
@RequestMapping("/api/tags")
@RequiredArgsConstructor
public class TagController {

    private final TagService tagService;

    @Operation(summary = "[API-302] 인기 태그", description = "권한: 전체 · 발행 글 기준 사용 수 내림차순")
    @GetMapping("/popular")
    public ApiResponse<List<TagDto.PopularTag>> getPopularTags(
            @RequestParam(defaultValue = "20") int limit) {
        // TODO [API-302] return ApiResponse.ok(tagService.getPopularTags(limit));
        return ApiResponse.ok(null);
    }
}
