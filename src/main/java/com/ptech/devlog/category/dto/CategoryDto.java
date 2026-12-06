package com.ptech.devlog.category.dto;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** 카테고리 API DTO (API-301, 406 ~ 408, 414) */
public class CategoryDto {

    private CategoryDto() {
    }

    /** [API-301] 카테고리 목록 항목 */
    public record CategoryResponse(Long categoryId, String name, String slug) {
    }

    /** 게시글 응답 안에 들어가는 카테고리 정보 */
    public record CategoryInfo(String name, String slug) {
    }

    /** [API-406] 카테고리 등록 요청 */
    public record CreateRequest(
            @NotBlank(message = "카테고리명은 필수입니다.")
            @Size(max = 30, message = "카테고리명은 30자 이하입니다.")
            String name,

            @NotBlank(message = "slug는 필수입니다.")
            @Pattern(regexp = "^[a-z0-9-]{2,30}$", message = "slug는 영문 소문자·숫자·- 2~30자입니다.")
            String slug,

            Integer sortOrder) {
    }

    /** [API-407] 카테고리 수정 요청 */
    public record UpdateRequest(
            @NotBlank(message = "카테고리명은 필수입니다.")
            @Size(max = 30, message = "카테고리명은 30자 이하입니다.")
            String name,

            @NotBlank(message = "slug는 필수입니다.")
            @Pattern(regexp = "^[a-z0-9-]{2,30}$", message = "slug는 영문 소문자·숫자·- 2~30자입니다.")
            String slug,

            Integer sortOrder,

            @NotBlank(message = "사용 여부는 필수입니다. (Y / N)")
            @Pattern(regexp = "^[YN]$", message = "사용 여부는 Y 또는 N입니다.")
            String useYn) {
    }

    /** [API-414] 카테고리 순서 변경 요청: 화면에 보이는 순서 그대로 전체 ID 목록 */
    public record OrderRequest(
            @NotEmpty(message = "카테고리 ID 목록은 필수입니다.")
            List<@NotNull Long> categoryIds) {
    }
}
