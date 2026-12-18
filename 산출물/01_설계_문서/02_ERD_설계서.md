# ERD 설계서 — DevLog (개발자 기술 블로그 플랫폼)

작성일: 2026-12-03

> 기본 프로젝트 범위의 테이블 11개입니다. 핵심은 게시글·댓글·카테고리·태그이고, 좋아요·북마크·조회 기록은 심화 프로젝트(AI 추천)의 행동 데이터로도 씁니다. 요구사항 ID는 요구사항 명세서 v1.7을 따릅니다. v1.2에서 신고(REPORT)·업로드 파일(UPLOAD_FILE)은 기능이 기본 범위에서 빠졌지만, 테이블과 엔티티는 향후 기능을 위해 그대로 둡니다.

## 문서 정보

| 항목       | 내용                                      |
|------------|-------------------------------------------|
| 프로젝트명 | DevLog — 개발자 기술 블로그 플랫폼 (가칭) |
| 문서 버전  | v1.6                                      |
| 작성자     | \[이름\]                                  |
| 검토자     | \[팀원\]                                  |
| 관련 문서  | 요구사항 명세서 v1.7, API 설계서 v1.7     |

### 개정 이력

| 버전 | 일자       | 변경 내용                                                                                               | 작성자   |
|------|------------|---------------------------------------------------------------------------------------------------------|----------|
| v1.0 | 2026-12-03 | 개발자 기술 블로그 주제로 최초 작성                                                                     | \[이름\] |
| v1.1 | 2026-12-03 | 작성자 통계(FR-308)·같은 카테고리의 글(FR-309)용 인덱스 2개 추가, 관련 요구사항 갱신 (테이블 추가 없음) | \[이름\] |
| v1.2 | 2026-12-09 | 팀원 감소(5명 → 4명)에 따라 기본 범위를 API 46개 → 35개로 축소. 테이블·컬럼 변경 없음. REPORT·UPLOAD_FILE은 기능 제외(테이블 유지), 통계 전용 인덱스 17·18은 보류 | 김대현 |
| v1.3 | 2026-12-11 | 관련 문서 버전 갱신(요구사항 명세서 v1.4, API 설계서 v1.4). 관리자 카테고리 목록(API-415)은 기존 CATEGORY 테이블 조회로 처리하며 테이블·컬럼·인덱스 변경 없음 | 김대현 |
| v1.4 | 2026-12-17 | 관련 문서 버전 갱신(요구사항 명세서 v1.5, API 설계서 v1.5). 관리자 글 목록(API-416)은 기존 POST·MEMBER 테이블 조회로 처리하며 테이블·컬럼·인덱스 변경 없음 | 김대현 |
| v1.5 | 2026-12-17 | 관련 문서 버전 갱신(요구사항 명세서 v1.6, API 설계서 v1.6). 회원 정지 사유는 저장하지 않기로 해 MEMBER 컬럼 추가 없음. 테이블·컬럼·인덱스 변경 없음 | 김대현 |
| v1.6 | 2026-12-18 | 관련 문서 버전 갱신(요구사항 명세서 v1.7, API 설계서 v1.7). 관리자 댓글 목록(API-417)은 기존 COMMENT·MEMBER 테이블 조회로 처리하며 테이블·컬럼·인덱스 변경 없음 | 김대현 |

## 1. 개요

### 1.1 DB 환경

| 구분     | 내용                                                           |
|----------|----------------------------------------------------------------|
| DBMS     | MySQL 8.0 (utf8mb4 / utf8mb4_general_ci)                       |
| 스키마명 | devlog                                                         |
| ORM      | Spring Data JPA (Hibernate), 동적 검색은 QueryDSL              |
| ddl-auto | 개발 update, 테스트 create-drop(Testcontainers), 운영 validate |
| 표기법   | IE(까마귀발) 표기법                                            |

### 1.2 명명 규칙

| 대상        | 규칙                                               | 예시                 |
|-------------|----------------------------------------------------|----------------------|
| 테이블      | 영문 대문자 + 언더스코어, 단수형                   | POST, POST_TAG       |
| PK          | 테이블명_ID, BIGINT AUTO_INCREMENT                 | POST_ID              |
| 여부 플래그 | \_YN, CHAR(1) 'Y'/'N'                              | HIDDEN_YN            |
| 일시        | \_AT, DATETIME                                     | PUBLISHED_AT         |
| 카운트      | \_CNT, INT                                         | LIKE_CNT             |
| 코드값      | VARCHAR + Java Enum (@Enumerated(EnumType.STRING)) | STATUS = 'PUBLISHED' |
| 인덱스      | UK\_ / IDX_테이블명_컬럼                           | IDX_POST_FEED        |

### 1.3 공통 컬럼

CREATED_AT(등록일시), UPDATED_AT(수정일시)는 MEMBER, CATEGORY, POST, COMMENT에 들어간다. JPA에서는 BaseTimeEntity(@MappedSuperclass + JPA Auditing)로 만든다. 연결·기록성 테이블(POST_TAG, POST_LIKE, BOOKMARK, POST_VIEW, REPORT, UPLOAD_FILE, TAG)은 CREATED_AT만 둔다.

## 2. ERD 다이어그램

```mermaid
erDiagram
MEMBER ||--o{ POST : "작성"
CATEGORY ||--o{ POST : "분류"
POST ||--o{ POST_TAG : ""
TAG ||--o{ POST_TAG : ""
POST ||--o{ COMMENT : "댓글"
MEMBER ||--o{ COMMENT : "작성"
COMMENT |o--o{ COMMENT : "대댓글"
POST ||--o{ POST_LIKE : ""
MEMBER ||--o{ POST_LIKE : "좋아요"
POST ||--o{ BOOKMARK : ""
MEMBER ||--o{ BOOKMARK : "북마크"
POST ||--o{ POST_VIEW : "조회 기록"
MEMBER |o--o{ POST_VIEW : ""
MEMBER ||--o{ REPORT : "신고"
MEMBER ||--o{ UPLOAD_FILE : "업로드"
```

GitHub·Notion에서는 그대로 그림으로 보이고, ERDCloud·dbdiagram에 옮겨 그릴 때 참고한다.

## 3. 테이블 목록

| No  | 테이블명    | 논리명      | 설명                                       | JPA 엔티티 | 관련 요구사항          |
|-----|-------------|-------------|--------------------------------------------|------------|------------------------|
| 1   | MEMBER      | 회원        | 일반 회원·작성자·관리자 계정 (ROLE로 구분) | Member     | FR-101~204, FR-801~802 |
| 2   | CATEGORY    | 카테고리    | 관리자가 관리하는 글 분류                  | Category   | FR-501, FR-804         |
| 3   | POST        | 게시글      | 기술 블로그 글                             | Post       | FR-301~307             |
| 4   | TAG         | 태그        | 태그 이름 사전                             | Tag        | FR-502                 |
| 5   | POST_TAG    | 게시글-태그 | 글과 태그의 N:M 연결                       | PostTag    | FR-303, FR-502         |
| 6   | COMMENT     | 댓글        | 댓글과 대댓글                              | Comment    | FR-401~404             |
| 7   | POST_LIKE   | 좋아요      | 회원별 글 좋아요                           | PostLike   | FR-601                 |
| 8   | BOOKMARK    | 북마크      | 회원별 글 북마크                           | Bookmark   | FR-602                 |
| 9   | POST_VIEW   | 조회 기록   | 조회수 중복 방지 + 추천용 조회 데이터      | PostView   | FR-302                 |
| 10  | REPORT      | 신고        | 글·댓글 신고와 처리 결과 (v1.2 기능 제외)  | Report     | (기본 범위 제외)       |
| 11  | UPLOAD_FILE | 업로드 파일 | 업로드한 이미지 메타정보 (v1.2 기능 제외)  | UploadFile | (기본 범위 제외)       |

## 4. 테이블 정의서

### 4.1 MEMBER (회원)

| No  | 컬럼명                  | 논리명         | 타입         | PK  | FK  | NULL | 기본값         | 설명                                                 |
|-----|-------------------------|----------------|--------------|-----|-----|------|----------------|------------------------------------------------------|
| 1   | MEMBER_ID               | 회원ID         | BIGINT       | Y   |     | N    | AUTO_INCREMENT |                                                      |
| 2   | EMAIL                   | 이메일         | VARCHAR(100) |     |     | N    |                | UNIQUE, 로그인 ID                                    |
| 3   | PASSWORD                | 비밀번호       | VARCHAR(255) |     |     | N    |                | BCrypt 해시                                          |
| 4   | USERNAME                | 아이디         | VARCHAR(30)  |     |     | N    |                | UNIQUE, 영문 소문자·숫자·\_ , 블로그 주소 /@username |
| 5   | NICKNAME                | 닉네임         | VARCHAR(30)  |     |     | N    |                | 화면 표시 이름                                       |
| 6   | BIO                     | 소개글         | VARCHAR(300) |     |     | Y    |                | 블로그 프로필 소개                                   |
| 7   | PROFILE_IMAGE_URL       | 프로필 이미지  | VARCHAR(500) |     |     | Y    |                |                                                      |
| 8   | ROLE                    | 역할           | VARCHAR(20)  |     |     | N    | 'USER'         | USER / WRITER / ADMIN                                |
| 9   | STATUS                  | 회원상태       | VARCHAR(20)  |     |     | N    | 'ACTIVE'       | ACTIVE / SUSPENDED / WITHDRAWN                       |
| 10  | WRITER_APPLY_STATUS     | 작성자신청상태 | VARCHAR(20)  |     |     | N    | 'NONE'         | NONE / PENDING / APPROVED / REJECTED                 |
| 11  | WRITER_APPLY_REASON     | 작성자신청사유 | VARCHAR(500) |     |     | Y    |                |                                                      |
| 12  | WRITER_APPLIED_AT       | 작성자신청일시 | DATETIME     |     |     | Y    |                |                                                      |
| 13  | LAST_LOGIN_AT           | 최근로그인일시 | DATETIME     |     |     | Y    |                |                                                      |
| 14  | WITHDRAWN_AT            | 탈퇴일시       | DATETIME     |     |     | Y    |                | 소프트 삭제                                          |
| 15  | CREATED_AT / UPDATED_AT | 공통           |              |     |     |      |                |                                                      |

작성자 신청은 회원 1명당 진행 중인 신청이 최대 1건이라 별도 테이블 대신 MEMBER 컬럼으로 둔다. 신청 이력까지 남겨야 하면 WRITER_APPLICATION 테이블로 분리한다.

### 4.2 CATEGORY (카테고리)

| No  | 컬럼명                  | 논리명     | 타입        | PK  | FK  | NULL | 기본값         | 설명                                     |
|-----|-------------------------|------------|-------------|-----|-----|------|----------------|------------------------------------------|
| 1   | CATEGORY_ID             | 카테고리ID | BIGINT      | Y   |     | N    | AUTO_INCREMENT |                                          |
| 2   | NAME                    | 카테고리명 | VARCHAR(30) |     |     | N    |                | UNIQUE. 예: 백엔드                       |
| 3   | SLUG                    | URL 이름   | VARCHAR(30) |     |     | N    |                | UNIQUE. 예: backend                      |
| 4   | SORT_ORDER              | 정렬순서   | INT         |     |     | N    | 0              |                                          |
| 5   | USE_YN                  | 사용여부   | CHAR(1)     |     |     | N    | 'Y'            | 글이 있는 카테고리는 삭제 대신 사용 중지 |
| 6   | CREATED_AT / UPDATED_AT | 공통       |             |     |     |      |                |                                          |

### 4.3 POST (게시글)

| No  | 컬럼명                  | 논리명     | 타입         | PK  | FK  | NULL | 기본값         | 설명                                     |
|-----|-------------------------|------------|--------------|-----|-----|------|----------------|------------------------------------------|
| 1   | POST_ID                 | 글ID       | BIGINT       | Y   |     | N    | AUTO_INCREMENT |                                          |
| 2   | WRITER_ID               | 작성자ID   | BIGINT       |     | Y   | N    |                | MEMBER.MEMBER_ID                         |
| 3   | CATEGORY_ID             | 카테고리ID | BIGINT       |     | Y   | Y    |                | 임시저장일 때는 NULL 허용, 발행 시 필수  |
| 4   | TITLE                   | 제목       | VARCHAR(100) |     |     | N    |                |                                          |
| 5   | CONTENT                 | 본문       | LONGTEXT     |     |     | Y    |                | 마크다운 원문. 임시저장일 때 NULL 허용   |
| 6   | SUMMARY                 | 요약       | VARCHAR(150) |     |     | Y    |                | 목록 미리보기. 비우면 본문에서 자동 생성 |
| 7   | THUMBNAIL_URL           | 썸네일     | VARCHAR(500) |     |     | Y    |                |                                          |
| 8   | STATUS                  | 글상태     | VARCHAR(20)  |     |     | N    | 'DRAFT'        | DRAFT / PUBLISHED / PRIVATE / DELETED    |
| 9   | HIDDEN_YN               | 숨김여부   | CHAR(1)      |     |     | N    | 'N'            | 관리자 숨김. 상태와 별개                 |
| 10  | VIEW_CNT                | 조회수     | INT          |     |     | N    | 0              | 중복 제외 집계                           |
| 11  | LIKE_CNT                | 좋아요수   | INT          |     |     | N    | 0              | 비정규화 카운트                          |
| 12  | COMMENT_CNT             | 댓글수     | INT          |     |     | N    | 0              | 비정규화 카운트                          |
| 13  | PUBLISHED_AT            | 발행일시   | DATETIME     |     |     | Y    |                | 처음 발행할 때 한 번만 기록              |
| 14  | DELETED_AT              | 삭제일시   | DATETIME     |     |     | Y    |                | STATUS = DELETED일 때                    |
| 15  | CREATED_AT / UPDATED_AT | 공통       |              |     |     |      |                |                                          |

카운트를 POST에 따로 두는 이유: 목록마다 COUNT 쿼리를 날리지 않으려는 비정규화다. 값은 UPDATE POST SET LIKE_CNT = LIKE_CNT + 1 처럼 DB에서 바로 증감해서 동시 요청에도 값이 꼬이지 않게 한다.

### 4.4 TAG (태그)

| No  | 컬럼명     | 논리명   | 타입        | PK  | FK  | NULL | 기본값            | 설명                                                         |
|-----|------------|----------|-------------|-----|-----|------|-------------------|--------------------------------------------------------------|
| 1   | TAG_ID     | 태그ID   | BIGINT      | Y   |     | N    | AUTO_INCREMENT    |                                                              |
| 2   | NAME       | 태그명   | VARCHAR(20) |     |     | N    |                   | UNIQUE, 소문자·공백 제거로 정규화 (spring boot → springboot) |
| 3   | CREATED_AT | 등록일시 | DATETIME    |     |     | N    | CURRENT_TIMESTAMP |                                                              |

### 4.5 POST_TAG (게시글-태그)

| No  | 컬럼명      | 논리명   | 타입     | PK  | FK  | NULL | 기본값            | 설명         |
|-----|-------------|----------|----------|-----|-----|------|-------------------|--------------|
| 1   | POST_TAG_ID | 연결ID   | BIGINT   | Y   |     | N    | AUTO_INCREMENT    |              |
| 2   | POST_ID     | 글ID     | BIGINT   |     | Y   | N    |                   | POST.POST_ID |
| 3   | TAG_ID      | 태그ID   | BIGINT   |     | Y   | N    |                   | TAG.TAG_ID   |
| 4   | CREATED_AT  | 등록일시 | DATETIME |     |     | N    | CURRENT_TIMESTAMP |              |

(POST_ID, TAG_ID)는 UNIQUE. 글 수정 시 태그는 기존 연결을 지우고 새로 연결한다.

### 4.6 COMMENT (댓글)

| No  | 컬럼명                  | 논리명     | 타입          | PK  | FK  | NULL | 기본값         | 설명                                                                   |
|-----|-------------------------|------------|---------------|-----|-----|------|----------------|------------------------------------------------------------------------|
| 1   | COMMENT_ID              | 댓글ID     | BIGINT        | Y   |     | N    | AUTO_INCREMENT |                                                                        |
| 2   | POST_ID                 | 글ID       | BIGINT        |     | Y   | N    |                | POST.POST_ID                                                           |
| 3   | WRITER_ID               | 작성자ID   | BIGINT        |     | Y   | N    |                | MEMBER.MEMBER_ID                                                       |
| 4   | PARENT_ID               | 부모댓글ID | BIGINT        |     | Y   | Y    |                | COMMENT.COMMENT_ID. NULL이면 일반 댓글, 값이 있으면 대댓글 (1단계까지) |
| 5   | CONTENT                 | 내용       | VARCHAR(1000) |     |     | N    |                | HTML 태그 제거 후 저장                                                 |
| 6   | DELETED_YN              | 삭제여부   | CHAR(1)       |     |     | N    | 'N'            | 대댓글이 있으면 '삭제된 댓글입니다'로 표시                             |
| 7   | HIDDEN_YN               | 숨김여부   | CHAR(1)       |     |     | N    | 'N'            | 관리자 숨김                                                            |
| 8   | CREATED_AT / UPDATED_AT | 공통       |               |     |     |      |                |                                                                        |

### 4.7 POST_LIKE (좋아요) · 4.8 BOOKMARK (북마크)

두 테이블은 구조가 같다.

| No  | 컬럼명                | 논리명   | 타입     | PK  | FK  | NULL | 기본값            | 설명                             |
|-----|-----------------------|----------|----------|-----|-----|------|-------------------|----------------------------------|
| 1   | LIKE_ID / BOOKMARK_ID | ID       | BIGINT   | Y   |     | N    | AUTO_INCREMENT    |                                  |
| 2   | POST_ID               | 글ID     | BIGINT   |     | Y   | N    |                   | POST.POST_ID                     |
| 3   | MEMBER_ID             | 회원ID   | BIGINT   |     | Y   | N    |                   | MEMBER.MEMBER_ID                 |
| 4   | CREATED_AT            | 등록일시 | DATETIME |     |     | N    | CURRENT_TIMESTAMP | 심화 추천에서 시간 가중치로 사용 |

(POST_ID, MEMBER_ID)는 UNIQUE. 취소하면 행을 삭제한다.

### 4.9 POST_VIEW (조회 기록)

| No  | 컬럼명     | 논리명   | 타입        | PK  | FK  | NULL | 기본값            | 설명                                                         |
|-----|------------|----------|-------------|-----|-----|------|-------------------|--------------------------------------------------------------|
| 1   | VIEW_ID    | 조회ID   | BIGINT      | Y   |     | N    | AUTO_INCREMENT    |                                                              |
| 2   | POST_ID    | 글ID     | BIGINT      |     | Y   | N    |                   | POST.POST_ID                                                 |
| 3   | MEMBER_ID  | 회원ID   | BIGINT      |     | Y   | Y    |                   | 비회원이면 NULL                                              |
| 4   | VIEWER_KEY | 조회자키 | VARCHAR(64) |     |     | N    |                   | 회원: 'M:' + 회원ID, 비회원: 'G:' + SHA-256(IP + User-Agent) |
| 5   | VIEW_DATE  | 조회일자 | DATE        |     |     | N    |                   |                                                              |
| 6   | CREATED_AT | 조회일시 | DATETIME    |     |     | N    | CURRENT_TIMESTAMP |                                                              |

(POST_ID, VIEWER_KEY, VIEW_DATE)는 UNIQUE. INSERT가 성공할 때만 POST.VIEW_CNT를 올리면 하루 1회만 집계된다.

### 4.10 REPORT (신고)

> v1.2: 신고 기능(FR-603·803)은 기본 범위에서 제외. 테이블과 엔티티는 향후 기능을 위해 유지한다.

| No  | 컬럼명        | 논리명   | 타입         | PK  | FK  | NULL | 기본값            | 설명                           |
|-----|---------------|----------|--------------|-----|-----|------|-------------------|--------------------------------|
| 1   | REPORT_ID     | 신고ID   | BIGINT       | Y   |     | N    | AUTO_INCREMENT    |                                |
| 2   | TARGET_TYPE   | 대상구분 | VARCHAR(20)  |     |     | N    |                   | POST / COMMENT                 |
| 3   | TARGET_ID     | 대상ID   | BIGINT       |     |     | N    |                   | POST_ID 또는 COMMENT_ID        |
| 4   | REPORTER_ID   | 신고자ID | BIGINT       |     | Y   | N    |                   | MEMBER.MEMBER_ID               |
| 5   | REASON_TYPE   | 신고사유 | VARCHAR(20)  |     |     | N    |                   | SPAM / ABUSE / COPYRIGHT / ETC |
| 6   | REASON_DETAIL | 상세사유 | VARCHAR(500) |     |     | Y    |                   |                                |
| 7   | STATUS        | 처리상태 | VARCHAR(20)  |     |     | N    | 'PENDING'         | PENDING / ACCEPTED / REJECTED  |
| 8   | HANDLED_BY    | 처리자ID | BIGINT       |     | Y   | Y    |                   | MEMBER.MEMBER_ID (관리자)      |
| 9   | HANDLED_AT    | 처리일시 | DATETIME     |     |     | Y    |                   |                                |
| 10  | CREATED_AT    | 신고일시 | DATETIME     |     |     | N    | CURRENT_TIMESTAMP |                                |

(TARGET_TYPE, TARGET_ID, REPORTER_ID)는 UNIQUE. 대상 테이블이 둘이라 TARGET_ID에는 DB FK를 걸지 않는다.

### 4.11 UPLOAD_FILE (업로드 파일)

> v1.2: 이미지 업로드(FR-701)는 기본 범위에서 제외. 테이블과 엔티티는 향후 기능을 위해 유지한다.

| No  | 컬럼명        | 논리명     | 타입         | PK  | FK  | NULL | 기본값            | 설명                           |
|-----|---------------|------------|--------------|-----|-----|------|-------------------|--------------------------------|
| 1   | FILE_ID       | 파일ID     | BIGINT       | Y   |     | N    | AUTO_INCREMENT    |                                |
| 2   | UPLOADER_ID   | 업로더ID   | BIGINT       |     | Y   | N    |                   | MEMBER.MEMBER_ID               |
| 3   | ORIGINAL_NAME | 원본파일명 | VARCHAR(255) |     |     | N    |                   |                                |
| 4   | STORED_NAME   | 저장파일명 | VARCHAR(100) |     |     | N    |                   | UNIQUE, UUID + 확장자          |
| 5   | FILE_URL      | 접근URL    | VARCHAR(500) |     |     | N    |                   | 본문·썸네일·프로필에 넣는 주소 |
| 6   | FILE_SIZE     | 파일크기   | BIGINT       |     |     | N    |                   | byte, 최대 5MB                 |
| 7   | CONTENT_TYPE  | MIME 타입  | VARCHAR(50)  |     |     | N    |                   | image/\* 만 허용               |
| 8   | CREATED_AT    | 등록일시   | DATETIME     |     |     | N    | CURRENT_TIMESTAMP |                                |

## 5. 관계 정의와 설계 이유

| No  | 부모          | 자식                | 관계              | FK                       | 설계 이유                                                                                                               |
|-----|---------------|---------------------|-------------------|--------------------------|-------------------------------------------------------------------------------------------------------------------------|
| 1   | MEMBER        | POST                | 1 : N             | WRITER_ID                | 작성자 한 명이 여러 글을 쓴다                                                                                           |
| 2   | CATEGORY      | POST                | 1 : N             | CATEGORY_ID              | 글은 하나의 큰 주제에 속한다. 분류가 겹치지 않아야 탐색 메뉴가 명확하다                                                 |
| 3   | POST ↔ TAG    | POST_TAG            | N : M             | POST_ID, TAG_ID          | 글 하나에 태그 여러 개, 태그 하나가 여러 글에 쓰인다. 카테고리로는 표현할 수 없는 세부 기술을 자유롭게 붙이기 위해 둔다 |
| 4   | POST          | COMMENT             | 1 : N             | POST_ID                  | 글 하나에 여러 댓글                                                                                                     |
| 5   | COMMENT       | COMMENT             | 1 : N (자기 참조) | PARENT_ID                | 대댓글을 별도 테이블 없이 표현. 깊이는 1단계로 제한해 조회 쿼리를 단순하게 유지                                         |
| 6   | MEMBER ↔ POST | POST_LIKE, BOOKMARK | N : M             | POST_ID, MEMBER_ID       | 회원과 글 사이의 관계 자체가 데이터라서 연결 테이블로 둔다. 등록일시를 추천에 쓴다                                      |
| 7   | POST          | POST_VIEW           | 1 : N             | POST_ID                  | 조회수 중복 방지와 추천용 조회 이력                                                                                     |
| 8   | MEMBER        | REPORT, UPLOAD_FILE | 1 : N             | REPORTER_ID, UPLOADER_ID | 누가 신고·업로드했는지 기록                                                                                             |

### N:M을 @ManyToMany가 아니라 연결 엔티티로 만드는 이유

- @ManyToMany는 연결 테이블에 컬럼(등록일시 등)을 추가할 수 없다. 좋아요·북마크는 등록일시가 추천에 필요하다.

- 연결 테이블을 엔티티로 두면 UNIQUE 제약, 개별 삭제, 쿼리 튜닝을 직접 제어할 수 있다.

- 그래서 POST_TAG, POST_LIKE, BOOKMARK 모두 PostTag, PostLike, Bookmark 엔티티 + 양쪽 @ManyToOne으로 만든다.

### JPA 매핑 원칙

- 모든 @ManyToOne은 fetch = LAZY.

- 양방향은 Post → postTags, Post → comments 정도만 두고 나머지는 단방향.

- 목록 조회의 N+1은 fetch join 또는 @BatchSize로 해결하고, 개선 전후 쿼리 수를 문서에 남긴다.

## 6. 인덱스 정의

| No  | 테이블    | 인덱스명                            | 컬럼                                | 유형   | 목적                                           |
|-----|-----------|-------------------------------------|-------------------------------------|--------|------------------------------------------------|
| 1   | MEMBER    | UK_MEMBER_EMAIL                     | EMAIL                               | UNIQUE | 로그인, 중복 확인                              |
| 2   | MEMBER    | UK_MEMBER_USERNAME                  | USERNAME                            | UNIQUE | 블로그 주소 조회                               |
| 3   | CATEGORY  | UK_CATEGORY_NAME / UK_CATEGORY_SLUG | NAME / SLUG                         | UNIQUE |                                                |
| 4   | POST      | IDX_POST_FEED                       | STATUS, HIDDEN_YN, PUBLISHED_AT     | 복합   | 피드 최신순                                    |
| 5   | POST      | IDX_POST_CATEGORY                   | CATEGORY_ID, STATUS, PUBLISHED_AT   | 복합   | 카테고리별 목록                                |
| 6   | POST      | IDX_POST_WRITER                     | WRITER_ID, STATUS, CREATED_AT       | 복합   | 블로그 페이지(피드 작성자 조건), 내 글 관리    |
| 7   | TAG       | UK_TAG_NAME                         | NAME                                | UNIQUE | 태그 재사용                                    |
| 8   | POST_TAG  | UK_POST_TAG                         | POST_ID, TAG_ID                     | UNIQUE | 중복 연결 방지                                 |
| 9   | POST_TAG  | IDX_POST_TAG_TAG                    | TAG_ID, POST_ID                     | 복합   | 태그별 글 조회                                 |
| 10  | COMMENT   | IDX_COMMENT_POST                    | POST_ID, PARENT_ID, CREATED_AT      | 복합   | 글별 댓글 계층 조회                            |
| 11  | POST_LIKE | UK_POST_LIKE                        | POST_ID, MEMBER_ID                  | UNIQUE | 중복 좋아요 방지                               |
| 12  | BOOKMARK  | UK_BOOKMARK                         | POST_ID, MEMBER_ID                  | UNIQUE | 중복 북마크 방지                               |
| 13  | BOOKMARK  | IDX_BOOKMARK_MEMBER                 | MEMBER_ID, CREATED_AT               | 복합   | 회원별 북마크 조회 (내 북마크 목록은 v1.2 제외) |
| 14  | POST_VIEW | UK_POST_VIEW                        | POST_ID, VIEWER_KEY, VIEW_DATE      | UNIQUE | 하루 1회 집계                                  |
| 15  | REPORT    | UK_REPORT                           | TARGET_TYPE, TARGET_ID, REPORTER_ID | UNIQUE | 중복 신고 방지 (엔티티에 선언, 기능은 v1.2 제외) |
| 16  | REPORT    | IDX_REPORT_STATUS                   | STATUS, CREATED_AT                  | 복합   | 관리자 신고 목록 (v1.2 보류)                   |
| 17  | POST_VIEW | IDX_POST_VIEW_DATE                  | VIEW_DATE, POST_ID                  | 복합   | 작성자 통계 집계 (v1.2 보류)                   |
| 18  | POST_LIKE | IDX_POST_LIKE_CREATED               | POST_ID, CREATED_AT                 | 복합   | 작성자 통계 집계 (v1.2 보류)                   |

인덱스는 처음부터 다 만들지 말고, 슬로우 쿼리 로그로 느린 쿼리를 확인한 뒤 추가하면서 EXPLAIN 결과와 응답 시간 전후를 기록하면 명세의 "슬로우 쿼리 개선" 항목을 채울 수 있다.

v1.2에서 작성자 통계(FR-308)와 같은 카테고리의 글(FR-309)은 기본 범위에서 제외했다. 통계 전용 인덱스 17·18은 보류하고, 슬로우 쿼리 개선 전후 비교는 피드 조회(IDX_POST_FEED·IDX_POST_CATEGORY·IDX_POST_TAG_TAG)를 대상으로 한다.

## 7. 코드 정의 (Java Enum)

| Enum              | 코드                                  | 의미                                  |
|-------------------|---------------------------------------|---------------------------------------|
| Role              | USER / WRITER / ADMIN                 | 일반 회원 / 작성자 / 관리자           |
| MemberStatus      | ACTIVE / SUSPENDED / WITHDRAWN        | 정상 / 정지 / 탈퇴                    |
| WriterApplyStatus | NONE / PENDING / APPROVED / REJECTED  | 신청 없음 / 대기 / 승인 / 반려        |
| PostStatus        | DRAFT / PUBLISHED / PRIVATE / DELETED | 임시저장 / 발행 / 비공개 / 삭제       |
| ReportTargetType  | POST / COMMENT                        | 신고 대상                             |
| ReportReason      | SPAM / ABUSE / COPYRIGHT / ETC        | 스팸·홍보 / 욕설·비방 / 저작권 / 기타 |
| ReportStatus      | PENDING / ACCEPTED / REJECTED         | 대기 / 숨김 처리 / 반려               |

PostStatus에 canChangeTo(next) 메서드를 두고 Post.changeStatus()에서 검사하면 상태 전환 규칙을 한 곳에서 관리할 수 있다.

## 8. 초기 데이터

| 테이블     | 데이터                                                                                                 |
|------------|--------------------------------------------------------------------------------------------------------|
| CATEGORY   | 백엔드(backend), 프론트엔드(frontend), DevOps(devops), CS(cs), AI·데이터(ai-data), 커리어·회고(career) |
| MEMBER     | admin (ADMIN), writer1·writer2 (WRITER), user1 (USER). 비밀번호는 BCrypt로 인코딩해서 넣기             |
| POST · TAG | 시연용 글 30개 이상, 태그 예: spring, jpa, docker, react, mysql, kubernetes                            |

## 9. 검토 및 승인

| 구분 | 이름 | 서명 | 일자 |
|------|------|------|------|
| 작성 |      |      |      |
| 검토 |      |      |      |
| 승인 |      |      |      |
