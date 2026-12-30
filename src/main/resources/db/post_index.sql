-- ============================================================
-- 피드 조회·검색용 인덱스 (작성: 김재익, FULLTEXT 설정 보완)
-- - 자동 실행되지 않음. DBeaver에서 DB마다 한 번씩 직접 실행
-- - 대상 DB: devlog, devlog_test (테스트를 돌리는 경우)
-- - 없으면 키워드 검색과 태그+카테고리 조회에서 SQL 오류 발생
-- ============================================================

-- 0. 사전 확인: 아래 인덱스가 이미 있으면 해당 번호는 건너뛰기
SHOW INDEX FROM post;
SHOW INDEX FROM post_tag;

-- 1. 기본 피드 최신순 조회·정렬
CREATE INDEX idx_post_feed_status_hidden_pub_id
    ON post (status, hidden_yn, published_at DESC, post_id DESC);

-- 2. 제목·요약 키워드 검색 (LIKE '%키워드%' 풀스캔 대체)
-- ngram: 두 글자 단위로 나눠 저장. 기본 설정이면 "스프링"으로 "스프링부트"를 찾지 못함
-- 불용어 OFF: 켜져 있으면 ngram에서 "java"처럼 a, i가 든 단어를 찾지 못함
-- 주의: 아래 SET과 ALTER는 같은 SQL 편집기에서 이어서 실행
-- ngram 없이 이미 만들었다면 먼저 실행: ALTER TABLE post DROP INDEX ft_post_title_summary;
SET SESSION innodb_ft_enable_stopword = OFF;
ALTER TABLE post
    ADD FULLTEXT INDEX ft_post_title_summary (title, summary) WITH PARSER ngram;
SET SESSION innodb_ft_enable_stopword = ON;

-- 3. 태그 + 카테고리 최신순 조회 (PostRepository의 FORCE INDEX 대상, 이름 변경 금지)
CREATE INDEX idx_post_feed_cat_latest
    ON post (status, hidden_yn, category_id, published_at DESC, post_id DESC);

-- 4. 태그별 글 조회
CREATE INDEX idx_post_tag_tag_post
    ON post_tag (tag_id, post_id);
