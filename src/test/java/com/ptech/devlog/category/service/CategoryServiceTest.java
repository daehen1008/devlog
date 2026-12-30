package com.ptech.devlog.category.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.never;

import java.util.List;
import java.util.Optional;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import com.ptech.devlog.category.dto.CategoryDto;
import com.ptech.devlog.category.entity.Category;
import com.ptech.devlog.category.repository.CategoryRepository;
import com.ptech.devlog.global.exception.BusinessException;
import com.ptech.devlog.global.exception.ErrorCode;

/**
 * CategoryService 단위 테스트 - 카테고리 목록 (API-301) + 관리자 카테고리 관리 (API-406 ~ 408, 415)
 */
@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    CategoryRepository categoryRepository;

    @InjectMocks
    CategoryService categoryService;

    // ===================================================
    // [API-301] 카테고리 목록
    // ===================================================

    @Test
    @DisplayName("[API-301] 사용 중(Y)인 카테고리만 순서대로 조회해서 응답으로 바꾼다")
    void getCategories_activeOnly() {
        given(categoryRepository.findAllByUseYnOrderBySortOrderAsc("Y"))
                .willReturn(List.of(category(1L, "백엔드", "backend", 1, "Y"), category(2L, "프론트엔드", "frontend", 2, "Y")));

        List<CategoryDto.CategoryResponse> result = categoryService.getCategories();

        assertThat(result).extracting(CategoryDto.CategoryResponse::slug).containsExactly("backend", "frontend");
        assertThat(result.get(0).categoryId()).isEqualTo(1L);
    }

    // ===================================================
    // [API-415] 관리자 카테고리 전체 목록
    // ===================================================

    @Test
    @DisplayName("[API-415] 사용 중지된 카테고리와 글 수까지 포함한 목록을 그대로 돌려준다")
    void getAdminCategories_returnsRepositoryResult() {
        List<CategoryDto.AdminCategoryItem> items = List.of(
                new CategoryDto.AdminCategoryItem(1L, "백엔드", "backend", 1, "Y", 3L),
                new CategoryDto.AdminCategoryItem(2L, "모바일", "mobile", 2, "N", 0L));
        given(categoryRepository.findAllWithPostCount()).willReturn(items);

        assertThat(categoryService.getAdminCategories()).isEqualTo(items);
    }

    // ===================================================
    // [API-406] 카테고리 등록
    // ===================================================
    @Nested
    @DisplayName("[API-406] 카테고리 등록")
    class Create {

        @Test
        @DisplayName("순서를 보내면 그 순서로 저장하고, 기본값으로 사용 중(Y)이다")
        void withSortOrder_saved() {
            given(categoryRepository.existsByName("데이터")).willReturn(false);
            given(categoryRepository.existsBySlug("data")).willReturn(false);
            givenSaveReturnsWithId(9L);

            CategoryDto.CategoryResponse result =
                    categoryService.createCategory(new CategoryDto.CreateRequest("데이터", "data", 5));

            Category saved = captureSaved();
            assertThat(result.categoryId()).isEqualTo(9L);
            assertThat(saved.getSortOrder()).isEqualTo(5);
            assertThat(saved.isUsed()).isTrue();
            then(categoryRepository).should(never()).findFirstByOrderBySortOrderDesc();
        }

        @Test
        @DisplayName("순서를 안 보내면 가장 큰 순서 + 1로 맨 뒤에 추가한다")
        void withoutSortOrder_appendedLast() {
            given(categoryRepository.existsByName("데이터")).willReturn(false);
            given(categoryRepository.existsBySlug("data")).willReturn(false);
            given(categoryRepository.findFirstByOrderBySortOrderDesc())
                    .willReturn(Optional.of(category(8L, "커리어", "career", 8, "Y")));
            givenSaveReturnsWithId(9L);

            categoryService.createCategory(new CategoryDto.CreateRequest("데이터", "data", null));

            assertThat(captureSaved().getSortOrder()).isEqualTo(9);
        }

        @Test
        @DisplayName("카테고리가 하나도 없고 순서를 안 보내면 순서는 1이다")
        void firstCategory_sortOrderOne() {
            given(categoryRepository.existsByName("데이터")).willReturn(false);
            given(categoryRepository.existsBySlug("data")).willReturn(false);
            given(categoryRepository.findFirstByOrderBySortOrderDesc()).willReturn(Optional.empty());
            givenSaveReturnsWithId(1L);

            categoryService.createCategory(new CategoryDto.CreateRequest("데이터", "data", null));

            assertThat(captureSaved().getSortOrder()).isEqualTo(1);
        }

        @Test
        @DisplayName("이름이 이미 있으면 409 DUPLICATE_CATEGORY_NAME")
        void duplicateName_conflict() {
            given(categoryRepository.existsByName("백엔드")).willReturn(true);

            assertBusinessException(() -> categoryService.createCategory(
                    new CategoryDto.CreateRequest("백엔드", "backend2", null)), ErrorCode.DUPLICATE_CATEGORY_NAME);
            then(categoryRepository).should(never()).save(any(Category.class));
        }

        @Test
        @DisplayName("slug가 이미 있으면 409 DUPLICATE_CATEGORY_SLUG")
        void duplicateSlug_conflict() {
            given(categoryRepository.existsByName("새 백엔드")).willReturn(false);
            given(categoryRepository.existsBySlug("backend")).willReturn(true);

            assertBusinessException(() -> categoryService.createCategory(
                    new CategoryDto.CreateRequest("새 백엔드", "backend", null)), ErrorCode.DUPLICATE_CATEGORY_SLUG);
            then(categoryRepository).should(never()).save(any(Category.class));
        }

        private void givenSaveReturnsWithId(Long id) {
            given(categoryRepository.save(any(Category.class))).willAnswer(inv -> {
                Category saved = inv.getArgument(0);
                ReflectionTestUtils.setField(saved, "id", id);
                return saved;
            });
        }

        private Category captureSaved() {
            ArgumentCaptor<Category> captor = ArgumentCaptor.forClass(Category.class);
            then(categoryRepository).should().save(captor.capture());
            return captor.getValue();
        }
    }

    // ===================================================
    // [API-407] 카테고리 수정
    // ===================================================
    @Nested
    @DisplayName("[API-407] 카테고리 수정")
    class Update {

        @Test
        @DisplayName("이름·slug·순서를 바꾸고 useYn이 N이면 사용 중지한다")
        void update_disable() {
            Category category = category(1L, "백엔드", "backend", 1, "Y");
            given(categoryRepository.findById(1L)).willReturn(Optional.of(category));
            given(categoryRepository.existsByNameAndIdNot("서버", 1L)).willReturn(false);
            given(categoryRepository.existsBySlugAndIdNot("server", 1L)).willReturn(false);

            CategoryDto.CategoryResponse result = categoryService.updateCategory(
                    1L, new CategoryDto.UpdateRequest("서버", "server", 3, "N"));

            assertThat(result.name()).isEqualTo("서버");
            assertThat(category.getSlug()).isEqualTo("server");
            assertThat(category.getSortOrder()).isEqualTo(3);
            assertThat(category.isUsed()).isFalse();
        }

        @Test
        @DisplayName("useYn이 Y면 사용 중지된 카테고리를 다시 사용한다")
        void update_enable() {
            Category category = category(1L, "백엔드", "backend", 1, "N");
            given(categoryRepository.findById(1L)).willReturn(Optional.of(category));
            given(categoryRepository.existsByNameAndIdNot("백엔드", 1L)).willReturn(false);
            given(categoryRepository.existsBySlugAndIdNot("backend", 1L)).willReturn(false);

            categoryService.updateCategory(1L, new CategoryDto.UpdateRequest("백엔드", "backend", null, "Y"));

            assertThat(category.isUsed()).isTrue();
            assertThat(category.getSortOrder()).isEqualTo(1);   // 순서를 안 보내면 그대로
        }

        @Test
        @DisplayName("없는 카테고리면 404 CATEGORY_NOT_FOUND")
        void notFound() {
            given(categoryRepository.findById(1L)).willReturn(Optional.empty());

            assertBusinessException(() -> categoryService.updateCategory(
                    1L, new CategoryDto.UpdateRequest("서버", "server", null, "Y")), ErrorCode.CATEGORY_NOT_FOUND);
        }

        @Test
        @DisplayName("다른 카테고리와 이름이 겹치면 409 DUPLICATE_CATEGORY_NAME")
        void duplicateName_conflict() {
            Category category = category(1L, "백엔드", "backend", 1, "Y");
            given(categoryRepository.findById(1L)).willReturn(Optional.of(category));
            given(categoryRepository.existsByNameAndIdNot("프론트엔드", 1L)).willReturn(true);

            assertBusinessException(() -> categoryService.updateCategory(
                    1L, new CategoryDto.UpdateRequest("프론트엔드", "backend", null, "Y")), ErrorCode.DUPLICATE_CATEGORY_NAME);
            assertThat(category.getName()).isEqualTo("백엔드");
        }

        @Test
        @DisplayName("다른 카테고리와 slug가 겹치면 409 DUPLICATE_CATEGORY_SLUG")
        void duplicateSlug_conflict() {
            Category category = category(1L, "백엔드", "backend", 1, "Y");
            given(categoryRepository.findById(1L)).willReturn(Optional.of(category));
            given(categoryRepository.existsByNameAndIdNot("백엔드", 1L)).willReturn(false);
            given(categoryRepository.existsBySlugAndIdNot("frontend", 1L)).willReturn(true);

            assertBusinessException(() -> categoryService.updateCategory(
                    1L, new CategoryDto.UpdateRequest("백엔드", "frontend", null, "Y")), ErrorCode.DUPLICATE_CATEGORY_SLUG);
            assertThat(category.getSlug()).isEqualTo("backend");
        }
    }

    // ===================================================
    // [API-408] 카테고리 삭제
    // ===================================================
    @Nested
    @DisplayName("[API-408] 카테고리 삭제")
    class Delete {

        @Test
        @DisplayName("글이 없는 카테고리는 삭제된다")
        void noPosts_deleted() {
            Category category = category(1L, "백엔드", "backend", 1, "Y");
            given(categoryRepository.findById(1L)).willReturn(Optional.of(category));
            given(categoryRepository.selCategoiesPostCount(1L)).willReturn(false);

            categoryService.deleteCategory(1L);

            then(categoryRepository).should().delete(category);
        }

        @Test
        @DisplayName("글이 있는 카테고리면 409 CATEGORY_IN_USE이고 삭제하지 않는다")
        void hasPosts_conflict() {
            Category category = category(1L, "백엔드", "backend", 1, "Y");
            given(categoryRepository.findById(1L)).willReturn(Optional.of(category));
            given(categoryRepository.selCategoiesPostCount(1L)).willReturn(true);

            assertBusinessException(() -> categoryService.deleteCategory(1L), ErrorCode.CATEGORY_IN_USE);
            then(categoryRepository).should(never()).delete(any(Category.class));
        }

        @Test
        @DisplayName("없는 카테고리면 404 CATEGORY_NOT_FOUND")
        void notFound() {
            given(categoryRepository.findById(1L)).willReturn(Optional.empty());

            assertBusinessException(() -> categoryService.deleteCategory(1L), ErrorCode.CATEGORY_NOT_FOUND);
        }
    }

    // ===================================================
    // 테스트 데이터
    // ===================================================

    private Category category(Long id, String name, String slug, int sortOrder, String useYn) {
        Category category = Category.builder().name(name).slug(slug).sortOrder(sortOrder).useYn(useYn).build();
        ReflectionTestUtils.setField(category, "id", id);
        return category;
    }

    private void assertBusinessException(ThrowingCallable action, ErrorCode expected) {
        assertThatThrownBy(action)
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(expected);
    }
}
