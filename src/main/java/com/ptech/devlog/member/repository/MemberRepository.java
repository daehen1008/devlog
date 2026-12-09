package com.ptech.devlog.member.repository;

import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberStatus;
import com.ptech.devlog.member.entity.MemberRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MemberRepository extends JpaRepository<Member, Long> {

    /** [API-401] 관리자 회원 검색 - null인 조건은 무시 */
    @Query("""
        select m from Member m
        where (:keyword is null
               or m.email    like concat('%', :keyword, '%')
               or m.username like concat('%', :keyword, '%')
               or m.nickname like concat('%', :keyword, '%'))
          and (:role   is null or m.role   = :role)
          and (:status is null or m.status = :status)
        """)
    Page<Member> searchForAdmin(@Param("keyword") String keyword,
                                @Param("role") MemberRole role,
                                @Param("status") MemberStatus status,
                                Pageable pageable);
}