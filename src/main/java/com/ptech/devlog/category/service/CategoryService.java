package com.ptech.devlog.category.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ptech.devlog.category.dto.CategoryDto;
import com.ptech.devlog.category.entity.Category;
import com.ptech.devlog.category.repository.CategoryRepository;
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;

import lombok.RequiredArgsConstructor;

/**
 * 카테고리 목록 (API-301) + 관리자 카테고리 관리 (API-406 ~ 408, 415)
 *
 * 조회 메서드는 클래스 기본값(readOnly = true)을 따르고,
 * 저장·수정·삭제 메서드에는 @Transactional을 따로 붙인다.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {
	
	private final CategoryRepository categoryRepository;

	/** [API-301] 카테고리 목록 - 사용중(useYn = Y)인 카테고리만, sortOrder 순 **/
	public List<CategoryDto.CategoryResponse> getCategories(){
		return categoryRepository.findAllByUseYnOrderBySortOrderAsc("Y")
								 .stream()
								 .map(CategoryDto.CategoryResponse::from)
								 .toList();
	}
	
	
	/** [API-415] 관리자 카테고리 목록 - keyword(이메일·아이디·닉네임), role, status 조건 검색 */
    public List<CategoryDto.AdminCategoryItem> getAdminCategories() {

    	return categoryRepository.findAllWithPostCount();
    }
    
    /** [API-406] 카테고리 등록 - 이름·slug가 이미 있으면 409 */
    @Transactional
    public CategoryDto.CategoryResponse createCategory(CategoryDto.CreateRequest request) {

        // 1. 중복 검사
        if (categoryRepository.existsByName(request.name())) {
            throw new BusinessException(ErrorCode.DUPLICATE_CATEGORY_NAME);
        }
        if (categoryRepository.existsBySlug(request.slug())) {
            throw new BusinessException(ErrorCode.DUPLICATE_CATEGORY_SLUG);
        }

        // 2. 순서: 안 보내면 현재 가장 큰 순서 + 1 (맨 뒤에 추가), 카테고리가 없으면 1
        Integer sortOrder = request.sortOrder();
        if (sortOrder == null) {
            sortOrder = categoryRepository.findFirstByOrderBySortOrderDesc()
                    .map(c -> c.getSortOrder() + 1)
                    .orElse(1);
        }

        // 3. 엔티티 만들기
        Category category = Category.builder()
                .name(request.name())
                .slug(request.slug())
                .sortOrder(sortOrder)
                .build();

        // 3. 저장 → ID가 채워진 엔티티가 돌아옴
        Category saved = categoryRepository.save(category);

        // 4. 응답 DTO로 변환
        return CategoryDto.CategoryResponse.from(saved);
    }
    
    /** [API-407] 카테고리 수정 - 없으면 404, 나를 제외하고 이름·slug가 겹치면 409 */
    @Transactional
    public CategoryDto.CategoryResponse updateCategory(Long categoryId, CategoryDto.UpdateRequest request) {

        // 1. 수정할 카테고리 찾기
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CATEGORY_NOT_FOUND));

        // 2. 중복 검사 (나 자신은 제외)
        if (categoryRepository.existsByNameAndIdNot(request.name(), categoryId)) {
            throw new BusinessException(ErrorCode.DUPLICATE_CATEGORY_NAME);
        }
        if (categoryRepository.existsBySlugAndIdNot(request.slug(), categoryId)) {
            throw new BusinessException(ErrorCode.DUPLICATE_CATEGORY_SLUG);
        }

        // 3. 값 바꾸기 (엔티티에 이미 있는 메서드 사용)
        category.update(request.name(), request.slug(), request.sortOrder());
        if ("Y".equals(request.useYn())) {
            category.enable();
        } else {
            category.disable();
        }

        // 4. save() 안 해도 @Transactional 끝날 때 변경 감지로 UPDATE 실행
        return CategoryDto.CategoryResponse.from(category);
    }
    /** [API-408] 카테고리 삭제 - 글이 있으면 409 CATEGORY_IN_USE (삭제 대신 useYn = N으로 수정) */
    @Transactional
    public void deleteCategory(Long categoryId) {
    	// 1. 삭제할 카테고리 찾기
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new BusinessException(ErrorCode.CATEGORY_NOT_FOUND));
    
        // 2. 삭제할 카테고리에 게시글이 있는지 찾기
        if(categoryRepository.selCategoiesPostCount(categoryId)) {
        	throw new BusinessException(ErrorCode.CATEGORY_IN_USE);
        }
        
        // 3. 카테고리 삭제
        categoryRepository.delete(category);
    }

}
