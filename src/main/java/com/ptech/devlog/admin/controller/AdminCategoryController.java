package com.ptech.devlog.admin.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.ptech.devlog.category.dto.CategoryDto;
import com.ptech.devlog.category.service.CategoryService;
import com.ptech.devlog.global.response.ApiResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

/**
 * 관리자 - 카테고리 API: 카테고리 등록·수정·삭제·순서 변경 (API-406 ~ 408, 414)
 * 응답은 모두 ApiResponse(success, code, message, data) 형식
 *
 * 구현 방법: 각 메서드의 TODO 줄처럼 서비스 메서드를 만들고 호출 결과를 ApiResponse.ok(...)에 담는다.
 */
@Tag(name = "관리자 - 카테고리", description = "카테고리 등록·수정·삭제·순서 변경 (API-406 ~ 408, 414)")
@RestController
@RequestMapping("/api/admin/categories")
@RequiredArgsConstructor
public class AdminCategoryController {

    private final CategoryService categoryService;

    @Operation(summary = "[API-406] 카테고리 등록", description = "권한: ADMIN · 오류: 409(이름·slug 중복)")
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public ApiResponse<CategoryDto.CategoryResponse> createCategory(
            @Valid @RequestBody CategoryDto.CreateRequest request) {
        // TODO [API-406] return ApiResponse.ok(categoryService.createCategory(request));
        return ApiResponse.ok(null);
    }

    @Operation(summary = "[API-407] 카테고리 수정", description = "권한: ADMIN · 오류: 404 CATEGORY_NOT_FOUND")
    @PutMapping("/{categoryId}")
    public ApiResponse<CategoryDto.CategoryResponse> updateCategory(
            @PathVariable Long categoryId,
            @Valid @RequestBody CategoryDto.UpdateRequest request) {
        // TODO [API-407] return ApiResponse.ok(categoryService.updateCategory(categoryId, request));
        return ApiResponse.ok(null);
    }

    @Operation(summary = "[API-408] 카테고리 삭제", description = "권한: ADMIN · 글이 있으면 409 CATEGORY_IN_USE (삭제 대신 useYn = N으로 수정)")
    @DeleteMapping("/{categoryId}")
    public ApiResponse<Void> deleteCategory(
            @PathVariable Long categoryId) {
        // TODO [API-408] return ApiResponse.ok(categoryService.deleteCategory(categoryId));
        return ApiResponse.ok();
    }

    @Operation(summary = "[API-414] 카테고리 순서 변경", description = "권한: ADMIN · 보낸 순서대로 SORT_ORDER를 1부터 다시 매김 · 오류: 400 INVALID_INPUT, 404 CATEGORY_NOT_FOUND")
    @PatchMapping("/order")
    public ApiResponse<List<CategoryDto.CategoryResponse>> changeOrder(
            @Valid @RequestBody CategoryDto.OrderRequest request) {
        // TODO [API-414] return ApiResponse.ok(categoryService.changeOrder(request));
        return ApiResponse.ok(null);
    }
}
