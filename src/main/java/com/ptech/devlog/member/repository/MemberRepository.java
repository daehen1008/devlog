package com.ptech.devlog.member.repository;

import com.ptech.devlog.member.entity.Member;
import com.ptech.devlog.member.entity.MemberStatus;
import com.ptech.devlog.member.entity.WriterApplyStatus;
import com.ptech.devlog.member.entity.MemberRole;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

//이메일 조회 시 회원이 존재하지 않는 경우를 안전하게 처리하기 위해 사용
import java.util.Optional;

public interface MemberRepository extends JpaRepository<Member, Long> {

    /** [API-002] 로그인용 이메일 조회 */
    Optional<Member> findByEmail(String email);
    
    /** [API-001, API-003] 이메일 중복 확인 */
    boolean existsByEmail(String email);

    /** [API-001, API-003] 아이디 중복 확인 */
    boolean existsByUsername(String username);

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
    
    /** [API-404] 작성자 신청 상태별 회원 조회 */
    Page<Member> findByWriterApplyStatus(WriterApplyStatus writerApplyStatus, Pageable pageable);
}