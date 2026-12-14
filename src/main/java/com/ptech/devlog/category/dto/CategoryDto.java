package com.ptech.devlog.category.dto;




import com.ptech.devlog.category.entity.Category;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;

/** 카테고리 API DTO (API-301, 406 ~ 408, 414) */
public class CategoryDto {

    private CategoryDto() {
    }

    /** 게시글 응답 안에 들어가는 카테고리 정보 */
    @Schema(name = "CategoryInfo", description = "게시글 응답 안에 들어가는 카테고리 정보")
    public record CategoryInfo(String name, String slug) {
    }
    
    /** [API-301, 406, 407] 카테고리 응답 */
    @Schema(name = "CategoryResponse", description = "[API-301, 406, 407] 카테고리 응답")
    public record CategoryResponse(Long categoryId, String name, String slug) {
        /** Category 엔티티 → 응답 DTO 변환 */
        public static CategoryResponse from(Category c) {
            return new CategoryResponse(c.getId(), c.getName(), c.getSlug());
        }
    }

    /** [API-406] 카테고리 등록 요청 */
    @Schema(name = "CategoryCreateRequest", description = "[API-406] 카테고리 등록 요청")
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
    @Schema(name = "CategoryUpdateRequest", description = "[API-407] 카테고리 수정 요청")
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
    
    /** [API-415] 관리자 회원 목록 항목 */
    @Schema(name = "AdminCategoryItem", description = "[API-415] 관리자 카테고리 목록 항목")
    public record AdminCategoryItem(
            Long categoryId,
            String name,
            String slug,
            Integer sortOrder,
            String useYn,
            Long postCount
    ) {
    }
    
}
