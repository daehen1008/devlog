package com.ptech.devlog.category.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ptech.devlog.category.dto.CategoryDto;
import com.ptech.devlog.category.entity.Category;

public interface CategoryRepository extends JpaRepository<Category, Long> {
	/** [API-415] 관리자 카테고리 전체 목록, sortOrder 오름차순*/
	@Query("""
            select new com.ptech.devlog.category.dto.CategoryDto$AdminCategoryItem(
                       c.id, c.name, c.slug, c.sortOrder, c.useYn, count(p))
            from Category c
            left join Post p
                   on p.category = c
                  and p.status <> com.ptech.devlog.post.entity.PostStatus.DELETED
            group by c.id, c.name, c.slug, c.sortOrder, c.useYn
            order by c.sortOrder asc
            """)
	List<CategoryDto.AdminCategoryItem> findAllWithPostCount();
	
	/** [API-301] 카테고리 전체 목록(일반 사용자,SortOrder 내림차순) */
	List<Category> findAllByUseYnOrderBySortOrderAsc(String useYn);
		
	/** [API-406] 카테고리명 중복 확인 */
	boolean existsByName(String name);

	/** [API-406] slug 중복 확인 */
	boolean existsBySlug(String slug);
	
	/** [API-406] sortOrder가 가장 큰 카테고리 (새 카테고리 순서 계산용) */
	Optional<Category> findFirstByOrderBySortOrderDesc();
	
	/** [API-407] 나를 제외하고 같은 카테고리명이 있는지 */
	boolean existsByNameAndIdNot(String name, Long id);

	/** [API-407] 나를 제외하고 같은 slug가 있는지 */
	boolean existsBySlugAndIdNot(String slug, Long id);
	
	/** [API-408] 삭제할 카테고리에 게시글이 있는지 
	 * @return */
	@Query("""
            select count(p) > 0
            from Post p
            where (p.category.id = :categoryId)
            """)
	boolean selCategoiesPostCount(@Param("categoryId") Long id);
	
}
