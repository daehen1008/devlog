package com.ptech.devlog.member.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.ptech.devlog.member.entity.Member;

/**
 * 회원 Repository 테스트
 *
 * 테스트 전용 MySQL 데이터베이스를 사용하여
 * 이메일 및 아이디의 UNIQUE 제약조건을 검증한다.
 */
@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
class SignupRepositoryTest {

    @Autowired
    private MemberRepository memberRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    /**
     * 테스트용 회원 객체 생성
     */
    private Member createMember(String email, String username) {

        return Member.builder()
                .email(email)
                .password("testEncodedPassword")
                .username(username)
                .nickname("테스트회원")
                .build();
    }

    /**
     * [API-001] 이메일 및 아이디 UNIQUE 제약조건 검증
     */
    @Test
    @DisplayName("[API-001] 같은 이메일·아이디로 두 번 저장하면 UNIQUE 제약 위반 예외가 발생한다")
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void duplicateEmailAndUsername() {

        // ===== Given: 테스트 환경 확인 =====

        // 실제 연결된 데이터베이스 이름 확인
        String databaseName = jdbcTemplate.queryForObject(
                "SELECT DATABASE()",
                String.class
        );

        // 개발용 DB에서는 테스트가 진행되지 않도록 차단
        assertEquals("devlog_test", databaseName);

        // 다른 테스트 데이터와 충돌하지 않도록 고유값 생성
        String suffix = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 10);

        String email = "repo" + suffix + "@devlog.com";
        String username = "repo" + suffix;

        TransactionTemplate transaction =
                new TransactionTemplate(transactionManager);

        // ===== When & Then: 이메일 중복 검증 =====

        assertThrows(
                DataIntegrityViolationException.class,
                () -> transaction.executeWithoutResult(status -> {

                    // 첫 번째 회원 저장
                    memberRepository.saveAndFlush(
                            createMember(email, username)
                    );

                    // 이메일은 동일하고 아이디는 다른 회원 저장
                    memberRepository.saveAndFlush(
                            createMember(email, username + "2")
                    );
                })
        );

        // ===== When & Then: 아이디 중복 검증 =====

        assertThrows(
                DataIntegrityViolationException.class,
                () -> transaction.executeWithoutResult(status -> {

                    // 첫 번째 회원 저장
                    memberRepository.saveAndFlush(
                            createMember(email, username)
                    );

                    // 이메일은 다르고 아이디는 동일한 회원 저장
                    memberRepository.saveAndFlush(
                            createMember("new" + email, username)
                    );
                })
        );

        // ===== Then: 테스트 데이터 롤백 확인 =====

        assertEquals(
                false,
                memberRepository.existsByEmail(email)
        );

        assertEquals(
                false,
                memberRepository.existsByUsername(username)
        );
    }
}