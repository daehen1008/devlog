package com.ptech.devlog.category.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.ActiveProfiles;

import com.ptech.devlog.category.dto.CategoryDto;
import com.ptech.devlog.category.entity.Category;
import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.post.entity.Post;
import com.ptech.devlog.post.entity.PostStatus;

import jakarta.persistence.EntityManager;

/**
 * CategoryRepository 슬라이스 테스트 - 직접 작성한 쿼리 (API-301, 408, 415)
 * - devlog_test DB 사용, 테스트가 끝나면 롤백
 */
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CategoryRepositoryTest {

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private EntityManager em;

    private Member writer;

    @BeforeEach
    void setUp() {
        writer = Member.builder()
                .email("category-test@example.com")
                .password("encoded-password")
                .username("categorytestuser")
                .nickname("카테고리테스트")
                .build();
        em.persist(writer);
    }

    @Test
    @DisplayName("[API-415] 카테고리별 글 수는 삭제된 글을 빼고 세고, 글이 없는 카테고리는 0이다")
    void findAllWithPostCount_excludesDeletedPosts() {
        // given: A에 글 3개(그중 1개 삭제), B에 글 0개
        Category a = saveCategory("테스트분류A", "test-cat-a", 901, "Y");
        Category b = saveCategory("테스트분류B", "test-cat-b", 902, "N");
        savePost(a, PostStatus.PUBLISHED);
        savePost(a, PostStatus.DRAFT);
        Post deleted = savePost(a, PostStatus.PUBLISHED);
        deleted.softDelete();
        em.flush();
        em.clear();

        // when
        List<CategoryDto.AdminCategoryItem> result = categoryRepository.findAllWithPostCount();

        // then
        CategoryDto.AdminCategoryItem itemA = find(result, a.getId());
        CategoryDto.AdminCategoryItem itemB = find(result, b.getId());
        assertThat(itemA.postCount()).isEqualTo(2L);
        assertThat(itemB.postCount()).isZero();
        assertThat(itemB.useYn()).isEqualTo("N");   // 관리자 목록에는 사용 중지된 카테고리도 나온다
    }

    @Test
    @DisplayName("[API-415] 정렬 순서(sortOrder) 오름차순으로 나온다")
    void findAllWithPostCount_orderedBySortOrder() {
        Category later = saveCategory("테스트분류뒤", "test-cat-later", 998, "Y");
        Category earlier = saveCategory("테스트분류앞", "test-cat-earlier", 997, "Y");
        em.flush();
        em.clear();

        List<Long> ids = categoryRepository.findAllWithPostCount().stream()
                .map(CategoryDto.AdminCategoryItem::categoryId)
                .toList();

        assertThat(ids.indexOf(earlier.getId())).isLessThan(ids.indexOf(later.getId()));
    }

    @Test
    @DisplayName("[API-301] 사용 중(Y)인 카테고리만 조회한다")
    void findAllByUseYn_activeOnly() {
        Category active = saveCategory("테스트분류사용", "test-cat-on", 903, "Y");
        Category inactive = saveCategory("테스트분류중지", "test-cat-off", 904, "N");
        em.flush();
        em.clear();

        List<Long> ids = categoryRepository.findAllByUseYnOrderBySortOrderAsc("Y").stream()
                .map(Category::getId)
                .toList();

        assertThat(ids).contains(active.getId()).doesNotContain(inactive.getId());
    }

    @Test
    @DisplayName("[API-408] 글이 있는 카테고리는 true, 없는 카테고리는 false")
    void selCategoiesPostCount() {
        Category used = saveCategory("테스트분류글있음", "test-cat-used", 905, "Y");
        Category empty = saveCategory("테스트분류글없음", "test-cat-empty", 906, "Y");
        savePost(used, PostStatus.DRAFT);
        em.flush();
        em.clear();

        assertThat(categoryRepository.selCategoiesPostCount(used.getId())).isTrue();
        assertThat(categoryRepository.selCategoiesPostCount(empty.getId())).isFalse();
    }

    @Test
    @DisplayName("[API-407] 이름·slug 중복 검사는 자기 자신을 빼고 한다")
    void existsByNameAndIdNot_excludesSelf() {
        Category mine = saveCategory("테스트분류내것", "test-cat-mine", 907, "Y");
        saveCategory("테스트분류남의것", "test-cat-other", 908, "Y");
        em.flush();

        assertThat(categoryRepository.existsByNameAndIdNot("테스트분류내것", mine.getId())).isFalse();
        assertThat(categoryRepository.existsByNameAndIdNot("테스트분류남의것", mine.getId())).isTrue();
        assertThat(categoryRepository.existsBySlugAndIdNot("test-cat-mine", mine.getId())).isFalse();
        assertThat(categoryRepository.existsBySlugAndIdNot("test-cat-other", mine.getId())).isTrue();
    }

    // ===================================================
    // 테스트 데이터
    // ===================================================

    private Category saveCategory(String name, String slug, int sortOrder, String useYn) {
        Category category = Category.builder().name(name).slug(slug).sortOrder(sortOrder).useYn(useYn).build();
        em.persist(category);
        return category;
    }

    private Post savePost(Category category, PostStatus status) {
        Post post = Post.builder()
                .writer(writer)
                .category(category)
                .title("카테고리 테스트 글")
                .content("본문")
                .status(status)
                .build();
        em.persist(post);
        return post;
    }

    private CategoryDto.AdminCategoryItem find(List<CategoryDto.AdminCategoryItem> items, Long categoryId) {
        return items.stream()
                .filter(item -> item.categoryId().equals(categoryId))
                .findFirst()
                .orElseThrow();
    }
}
