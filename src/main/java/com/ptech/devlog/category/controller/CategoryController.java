package com.ptech.devlog.category.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ptech.devlog.category.dto.CategoryDto;
import com.ptech.devlog.category.service.CategoryService;
import com.ptech.devlog.global.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import lombok.RequiredArgsConstructor;

/**
 * 카테고리 API: 카테고리 목록 (API-301)
 * 응답은 모두 ApiResponse(success, code, message, data) 형식
 *
 * 구현 방법: 각 메서드의 TODO 줄처럼 서비스 메서드를 만들고 호출 결과를 ApiResponse.ok(...)에 담는다.
 */
@Tag(name = "카테고리", description = "카테고리 목록 (API-301)")
@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    @Operation(summary = "[API-301] 카테고리 목록", description = "권한: 전체 · 사용 중(useYn = Y)인 카테고리만, sortOrder 순")
    @GetMapping
    public ApiResponse<List<CategoryDto.CategoryResponse>> getCategories() {
        // TODO [API-301] return ApiResponse.ok(categoryService.getCategories());
        return ApiResponse.ok(null);
    }
}
