# API 설계서 — DevLog (개발자 기술 블로그 플랫폼)

작성일: 2026-12-03

> 기본 프로젝트 API 46개입니다. 이 문서는 구현 전 설계 기준이고, 구현하면서 springdoc-openapi(Swagger)로 같은 내용을 자동 문서화합니다. 요구사항 ID와 테이블은 요구사항 명세서·ERD 설계서 v1.1을 따릅니다.

## 문서 정보

| 항목       | 내용                                      |
|------------|-------------------------------------------|
| 프로젝트명 | DevLog — 개발자 기술 블로그 플랫폼 (가칭) |
| 문서 버전  | v1.1                                      |
| 작성자     | \[이름\]                                  |
| 검토자     | \[팀원\]                                  |
| 관련 문서  | 요구사항 명세서 v1.1, ERD 설계서 v1.1     |

### 개정 이력

| 버전 | 일자       | 변경 내용                                                                                                         | 작성자   |
|------|------------|-------------------------------------------------------------------------------------------------------------------|----------|
| v1.0 | 2026-12-03 | 개발자 기술 블로그 주제로 최초 작성                                                                               | \[이름\] |
| v1.1 | 2026-12-03 | API-018 작성자 통계, API-111 같은 카테고리의 글, API-413 신고 상세, API-414 카테고리 순서 변경 추가 (42개 → 46개) | \[이름\] |

## 1. 기본 정보

| 항목            | 내용                                                            |
|-----------------|-----------------------------------------------------------------|
| Base URL (개발) | http://localhost:8080                                           |
| Swagger UI      | http://localhost:8080/swagger-ui/index.html                     |
| 데이터 형식     | JSON (UTF-8). 이미지 업로드만 multipart/form-data               |
| 인증            | JWT 액세스 토큰, 헤더 Authorization: Bearer {token}, 유효 1시간 |
| 권한 표기       | 전체(비회원 포함) / 회원(로그인) / WRITER / ADMIN / 본인        |

## 2. 공통 규약

### 2.1 공통 응답 형식

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공했습니다.",
  "data": {}
}
```

실패 시 success는 false, data는 null이다. 입력값 오류(INVALID_INPUT)일 때만 data에 필드별 오류 목록을 담는다.

```json
{
  "success": false,
  "code": "INVALID_INPUT",
  "message": "입력값이 올바르지 않습니다.",
  "data": [
    {
      "field": "title",
      "reason": "제목은 필수입니다."
    }
  ]
}
```

@RestControllerAdvice에서 비즈니스 예외(ErrorCode Enum), @Valid 검증 실패, 인증·인가 실패를 모두 이 형식으로 바꾼다. 인증·인가 실패는 Security의 AuthenticationEntryPoint·AccessDeniedHandler에서 같은 형식으로 응답한다.

### 2.2 페이징

요청: page(기본 1), size(기본 10, 최대 50). 응답 data:

```json
{
  "content": [],
  "page": 1,
  "size": 10,
  "totalElements": 57,
  "totalPages": 6,
  "hasNext": true
}
```

### 2.3 기타 규약

- 날짜시간 형식: yyyy-MM-dd'T'HH:mm:ss

- 필드 이름: camelCase / URL: 소문자, 자원은 복수형 명사

- 코드값(상태·역할)은 Enum 이름 그대로 주고받는다

- 작성자 정보는 어디서나 같은 형태로 내려준다: { "username", "nickname", "profileImageUrl" }

## 3. 오류 코드

| HTTP | 코드                                 | 메시지                                       | 발생 상황                   |
|------|--------------------------------------|----------------------------------------------|-----------------------------|
| 400  | INVALID_INPUT                        | 입력값이 올바르지 않습니다.                  | @Valid 실패, 형식 오류      |
| 400  | REPLY_DEPTH_EXCEEDED                 | 대댓글에는 답글을 달 수 없습니다.            | 대댓글의 대댓글             |
| 400  | CATEGORY_NOT_AVAILABLE               | 사용할 수 없는 카테고리입니다.               | 사용 중지된 카테고리로 발행 |
| 400  | FILE_TYPE_NOT_ALLOWED                | 이미지 파일만 업로드할 수 있습니다.          | 확장자·MIME 불일치          |
| 400  | FILE_SIZE_EXCEEDED                   | 5MB 이하 파일만 업로드할 수 있습니다.        | 크기 초과                   |
| 401  | UNAUTHORIZED                         | 로그인이 필요합니다.                         | 토큰 없음·위조              |
| 401  | TOKEN_EXPIRED                        | 로그인이 만료되었습니다.                     | 토큰 만료                   |
| 401  | LOGIN_FAILED                         | 이메일 또는 비밀번호가 일치하지 않습니다.    | 로그인 실패                 |
| 403  | FORBIDDEN                            | 접근 권한이 없습니다.                        | 역할 부족, 본인 것이 아님   |
| 403  | ACCOUNT_SUSPENDED                    | 이용이 정지된 계정입니다.                    | 정지 회원 로그인            |
| 404  | MEMBER_NOT_FOUND                     | 회원을 찾을 수 없습니다.                     | 없는 회원·탈퇴 회원 블로그  |
| 404  | POST_NOT_FOUND                       | 게시글을 찾을 수 없습니다.                   | 없음, 삭제됨, 볼 권한 없음  |
| 404  | COMMENT_NOT_FOUND                    | 댓글을 찾을 수 없습니다.                     |                             |
| 404  | CATEGORY_NOT_FOUND                   | 카테고리를 찾을 수 없습니다.                 |                             |
| 404  | LIKE_NOT_FOUND / BOOKMARK_NOT_FOUND  | 좋아요(북마크) 기록이 없습니다.              | 안 한 것을 취소             |
| 409  | DUPLICATE_EMAIL / DUPLICATE_USERNAME | 이미 사용 중인 이메일(아이디)입니다.         | 회원가입                    |
| 409  | ALREADY_LIKED / ALREADY_BOOKMARKED   | 이미 좋아요(북마크)한 글입니다.              | 중복 요청                   |
| 409  | ALREADY_REPORTED                     | 이미 신고한 대상입니다.                      | 중복 신고                   |
| 409  | ALREADY_APPLIED                      | 이미 작성자 신청이 접수되어 있습니다.        | 중복 신청                   |
| 409  | INVALID_POST_STATUS_TRANSITION       | 현재 상태에서 변경할 수 없습니다.            | 상태 전환 규칙 위반         |
| 409  | CATEGORY_IN_USE                      | 게시글이 있는 카테고리는 삭제할 수 없습니다. | 카테고리 삭제               |
| 500  | INTERNAL_ERROR                       | 서버 오류가 발생했습니다.                    | 예상하지 못한 오류          |

## 4. API 목록

| API ID  | 분류   | 기능                    | Method | URI                                       | 권한                       | 요구사항 |
|---------|--------|-------------------------|--------|-------------------------------------------|----------------------------|----------|
| API-001 | 인증   | 회원가입                | POST   | /api/auth/signup                          | 전체                       | FR-101   |
| API-002 | 인증   | 로그인                  | POST   | /api/auth/login                           | 전체                       | FR-102   |
| API-003 | 인증   | 이메일·아이디 중복 확인 | GET    | /api/auth/availability                    | 전체                       | FR-101   |
| API-011 | 회원   | 내 정보 조회            | GET    | /api/members/me                           | 회원                       | FR-201   |
| API-012 | 회원   | 내 정보 수정            | PATCH  | /api/members/me                           | 회원                       | FR-201   |
| API-013 | 회원   | 비밀번호 변경           | PATCH  | /api/members/me/password                  | 회원                       | FR-202   |
| API-014 | 회원   | 회원 탈퇴               | DELETE | /api/members/me                           | 회원                       | FR-203   |
| API-015 | 회원   | 작성자 신청             | POST   | /api/members/me/writer-application        | USER                       | FR-204   |
| API-016 | 회원   | 내 글 관리 목록         | GET    | /api/members/me/posts                     | WRITER                     | FR-307   |
| API-017 | 회원   | 내 북마크 목록          | GET    | /api/members/me/bookmarks                 | 회원                       | FR-604   |
| API-018 | 회원   | 작성자 통계             | GET    | /api/members/me/stats                     | WRITER                     | FR-308   |
| API-021 | 블로그 | 블로그 정보             | GET    | /api/blogs/{username}                     | 전체                       | FR-205   |
| API-022 | 블로그 | 블로그 글 목록          | GET    | /api/blogs/{username}/posts               | 전체                       | FR-205   |
| API-101 | 게시글 | 피드 (글 목록)          | GET    | /api/posts                                | 전체                       | FR-301   |
| API-102 | 게시글 | 글 상세                 | GET    | /api/posts/{postId}                       | 전체 (조회 범위 규칙 적용) | FR-302   |
| API-103 | 게시글 | 글 작성                 | POST   | /api/posts                                | WRITER                     | FR-303   |
| API-104 | 게시글 | 글 수정                 | PUT    | /api/posts/{postId}                       | WRITER 본인                | FR-304   |
| API-105 | 게시글 | 글 상태 변경            | PATCH  | /api/posts/{postId}/status                | WRITER 본인                | FR-305   |
| API-106 | 게시글 | 글 삭제                 | DELETE | /api/posts/{postId}                       | WRITER 본인                | FR-306   |
| API-107 | 반응   | 좋아요                  | POST   | /api/posts/{postId}/likes                 | 회원                       | FR-601   |
| API-108 | 반응   | 좋아요 취소             | DELETE | /api/posts/{postId}/likes                 | 회원                       | FR-601   |
| API-109 | 반응   | 북마크                  | POST   | /api/posts/{postId}/bookmarks             | 회원                       | FR-602   |
| API-110 | 반응   | 북마크 취소             | DELETE | /api/posts/{postId}/bookmarks             | 회원                       | FR-602   |
| API-111 | 게시글 | 같은 카테고리의 글      | GET    | /api/posts/{postId}/related               | 전체                       | FR-309   |
| API-201 | 댓글   | 댓글 목록               | GET    | /api/posts/{postId}/comments              | 전체                       | FR-401   |
| API-202 | 댓글   | 댓글 작성               | POST   | /api/posts/{postId}/comments              | 회원                       | FR-402   |
| API-203 | 댓글   | 댓글 수정               | PATCH  | /api/comments/{commentId}                 | 본인                       | FR-403   |
| API-204 | 댓글   | 댓글 삭제               | DELETE | /api/comments/{commentId}                 | 본인 / 글 작성자 / ADMIN   | FR-404   |
| API-301 | 분류   | 카테고리 목록           | GET    | /api/categories                           | 전체                       | FR-501   |
| API-302 | 분류   | 인기 태그               | GET    | /api/tags/popular                         | 전체                       | FR-501   |
| API-303 | 파일   | 이미지 업로드           | POST   | /api/files/images                         | 회원                       | FR-701   |
| API-304 | 신고   | 신고하기                | POST   | /api/reports                              | 회원                       | FR-603   |
| API-401 | 관리자 | 회원 목록               | GET    | /api/admin/members                        | ADMIN                      | FR-801   |
| API-402 | 관리자 | 회원 역할 변경          | PATCH  | /api/admin/members/{memberId}/role        | ADMIN                      | FR-801   |
| API-403 | 관리자 | 회원 정지·해제          | PATCH  | /api/admin/members/{memberId}/status      | ADMIN                      | FR-801   |
| API-404 | 관리자 | 작성자 신청 목록        | GET    | /api/admin/writer-applications            | ADMIN                      | FR-802   |
| API-405 | 관리자 | 작성자 신청 승인·반려   | PATCH  | /api/admin/writer-applications/{memberId} | ADMIN                      | FR-802   |
| API-406 | 관리자 | 카테고리 등록           | POST   | /api/admin/categories                     | ADMIN                      | FR-804   |
| API-407 | 관리자 | 카테고리 수정           | PUT    | /api/admin/categories/{categoryId}        | ADMIN                      | FR-804   |
| API-408 | 관리자 | 카테고리 삭제           | DELETE | /api/admin/categories/{categoryId}        | ADMIN                      | FR-804   |
| API-409 | 관리자 | 신고 목록               | GET    | /api/admin/reports                        | ADMIN                      | FR-803   |
| API-410 | 관리자 | 신고 처리               | PATCH  | /api/admin/reports/{reportId}             | ADMIN                      | FR-803   |
| API-411 | 관리자 | 글 숨김·해제            | PATCH  | /api/admin/posts/{postId}/hidden          | ADMIN                      | FR-805   |
| API-412 | 관리자 | 댓글 숨김·해제          | PATCH  | /api/admin/comments/{commentId}/hidden    | ADMIN                      | FR-805   |
| API-413 | 관리자 | 신고 상세 (원문 보기)   | GET    | /api/admin/reports/{reportId}             | ADMIN                      | FR-803   |
| API-414 | 관리자 | 카테고리 순서 변경      | PATCH  | /api/admin/categories/order               | ADMIN                      | FR-804   |

## 5. API 상세 명세

### 5.1 \[API-001\] 회원가입

POST /api/auth/signup · 전체

| 필드     | 타입   | 필수 | 제약                            | 설명                   |
|----------|--------|------|---------------------------------|------------------------|
| email    | String | Y    | 이메일 형식, 100자              | 로그인 ID              |
| password | String | Y    | 8~20자, 영문·숫자·특수문자 포함 |                        |
| username | String | Y    | 영문 소문자·숫자·\_ 4~20자      | 블로그 주소 /@username |
| nickname | String | Y    | 2~20자                          |                        |

응답 201 CREATED, data = { "memberId": 5, "username": "devkim" }

오류: 400 INVALID_INPUT, 409 DUPLICATE_EMAIL, 409 DUPLICATE_USERNAME

### 5.2 \[API-002\] 로그인

POST /api/auth/login · 전체

Request:

```json
{
  "email": "writer1@devlog.com",
  "password": "Passw0rd!"
}
```

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공했습니다.",
  "data": {
    "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
    "tokenType": "Bearer",
    "expiresIn": 3600,
    "member": {
      "memberId": 2,
      "username": "writer1",
      "nickname": "백엔드김",
      "role": "WRITER"
    }
  }
}
```

오류: 401 LOGIN_FAILED (이메일 없음과 비밀번호 불일치를 구분하지 않음), 403 ACCOUNT_SUSPENDED, 탈퇴 회원은 401 LOGIN_FAILED

### 5.3 \[API-101\] 피드 (글 목록)

GET /api/posts · 전체

| 파라미터   | 타입    | 기본값 | 설명                                                |
|------------|---------|--------|-----------------------------------------------------|
| sort       | String  | latest | latest(발행일 최신순) / popular(좋아요 → 조회수 순) |
| period     | String  | week   | popular일 때만: week / month / all                  |
| category   | String  |        | 카테고리 slug (예: backend)                         |
| tag        | String  |        | 태그명 (예: jpa)                                    |
| keyword    | String  |        | 제목·요약 검색                                      |
| page, size | Integer | 1, 10  |                                                     |

요청 예: GET /api/posts?sort=latest&category=backend&tag=jpa&page=1

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공했습니다.",
  "data": {
    "content": [
      {
        "postId": 31,
        "title": "JPA N+1 문제, fetch join으로 해결하기",
        "summary": "목록 조회에서 쿼리가 101번 나가던 문제를 ...",
        "thumbnailUrl": "http://localhost:8080/files/3f2a.png",
        "writer": {
          "username": "writer1",
          "nickname": "백엔드김",
          "profileImageUrl": null
        },
        "category": {
          "name": "백엔드",
          "slug": "backend"
        },
        "tags": [
          "jpa",
          "spring"
        ],
        "likeCount": 12,
        "commentCount": 3,
        "viewCount": 240,
        "publishedAt": "2026-12-02T21:10:00"
      }
    ],
    "page": 1,
    "size": 10,
    "totalElements": 1,
    "totalPages": 1,
    "hasNext": false
  }
}
```

구현: 필터 조합은 QueryDSL BooleanExpression으로 만들고(조건이 null이면 무시), 태그 필터는 POST_TAG 조인. EXPLAIN 결과를 문서에 남긴다.

### 5.4 \[API-102\] 글 상세

GET /api/posts/{postId} · 전체 (요구사항 명세서 4.3 조회 범위 규칙)

| 응답 필드                                     | 타입               | 설명                                                |
|-----------------------------------------------|--------------------|-----------------------------------------------------|
| postId, title, content, summary, thumbnailUrl |                    | content는 마크다운 원문                             |
| status                                        | String             | 본인이 볼 때만 의미 있음 (DRAFT/PRIVATE 표시용)     |
| hidden                                        | Boolean            | 관리자 숨김 여부 (본인·관리자에게만 true가 보임)    |
| writer                                        | Object             | username, nickname, profileImageUrl, bio            |
| category, tags                                | Object, String\[\] |                                                     |
| likeCount, commentCount, viewCount            | Integer            | viewCount는 이번 조회 반영 후 값                    |
| liked, bookmarked                             | Boolean            | 로그인한 경우 내 좋아요·북마크 여부, 비회원은 false |
| isOwner                                       | Boolean            | 수정·삭제 버튼 표시용                               |
| publishedAt, updatedAt                        | String             |                                                     |

조회수: 요구사항 명세서 4.4 규칙(하루 1회, 본인 제외). 오류: 404 POST_NOT_FOUND

### 5.5 \[API-103\] 글 작성 · \[API-104\] 글 수정

POST /api/posts · PUT /api/posts/{postId} · WRITER (수정은 본인)

| 필드         | 타입       | 필수        | 제약               | 설명                                                |
|--------------|------------|-------------|--------------------|-----------------------------------------------------|
| title        | String     | Y           | 100자              |                                                     |
| content      | String     | 발행 시 Y   |                    | 마크다운                                            |
| summary      | String     | N           | 150자              | 비우면 본문 앞 150자를 마크다운 기호 빼고 자동 생성 |
| categoryId   | Long       | 발행 시 Y   | 사용 중인 카테고리 |                                                     |
| tags         | String\[\] | N           | 최대 10개, 각 20자 | 없는 태그는 자동 생성                               |
| thumbnailUrl | String     | N           |                    | API-303으로 받은 URL                                |
| status       | String     | Y (작성 시) | DRAFT / PUBLISHED  | 수정 API에는 없음. 상태는 API-105로만 변경          |

```json
{
  "title": "JPA N+1 문제, fetch join으로 해결하기",
  "content": "## 문제 상황\n게시글 목록을 조회할 때 ...",
  "summary": null,
  "categoryId": 1,
  "tags": [
    "JPA",
    "Spring Boot"
  ],
  "thumbnailUrl": null,
  "status": "PUBLISHED"
}
```

태그는 저장할 때 소문자·공백 제거로 정리된다 (JPA → jpa, Spring Boot → springboot).

응답: 작성 201 { "postId": 31, "status": "PUBLISHED" }, 수정 200 { "postId": 31 }

오류: 400 INVALID_INPUT, 400 CATEGORY_NOT_AVAILABLE, 403 FORBIDDEN (작성자 아님·남의 글), 404 POST_NOT_FOUND

### 5.6 \[API-105\] 글 상태 변경 · \[API-106\] 글 삭제

PATCH /api/posts/{postId}/status · WRITER 본인

Request:

```json
{ "status": "PRIVATE" } → 응답 { "postId": 31, "status": "PRIVATE" }
```

전환 규칙은 요구사항 명세서 4.2. 위반 시 409 INVALID_POST_STATUS_TRANSITION (예: PUBLISHED → DRAFT). DRAFT → PUBLISHED일 때 카테고리·본문이 비어 있으면 400 INVALID_INPUT.

DELETE /api/posts/{postId}는 상태를 DELETED로 바꾸는 소프트 삭제다. 응답 200, data null.

### 5.7 \[API-107~110\] 좋아요 · 북마크

| API                                  | 성공 응답 data                      | 오류                                  |
|--------------------------------------|-------------------------------------|---------------------------------------|
| POST /api/posts/{postId}/likes       | { "liked": true, "likeCount": 13 }  | 409 ALREADY_LIKED, 404 POST_NOT_FOUND |
| DELETE /api/posts/{postId}/likes     | { "liked": false, "likeCount": 12 } | 404 LIKE_NOT_FOUND                    |
| POST /api/posts/{postId}/bookmarks   | { "bookmarked": true }              | 409 ALREADY_BOOKMARKED                |
| DELETE /api/posts/{postId}/bookmarks | { "bookmarked": false }             | 404 BOOKMARK_NOT_FOUND                |

발행 글에만 가능하다. 동시에 같은 요청이 두 번 와도 UNIQUE 제약 위반을 잡아 409로 바꾼다.

### 5.8 \[API-201\] 댓글 목록 · \[API-202\] 댓글 작성

GET /api/posts/{postId}/comments · 전체 — 일반 댓글을 등록순으로 페이징하고, 각 댓글에 대댓글을 모두 붙여 준다.

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공했습니다.",
  "data": {
    "content": [
      {
        "commentId": 7,
        "content": "fetch join이랑 페이징 같이 쓰면 경고 뜨던데 어떻게 하셨나요?",
        "writer": {
          "username": "user1",
          "nickname": "주니어박",
          "profileImageUrl": null
        },
        "deleted": false,
        "isOwner": false,
        "canDelete": true,
        "createdAt": "2026-12-02T22:00:00",
        "replies": [
          {
            "commentId": 8,
            "content": "컬렉션은 @BatchSize로 바꿨어요!",
            "writer": {
              "username": "writer1",
              "nickname": "백엔드김",
              "profileImageUrl": null
            },
            "deleted": false,
            "isOwner": false,
            "canDelete": true,
            "createdAt": "2026-12-02T22:15:00"
          }
        ]
      }
    ],
    "page": 1,
    "size": 20,
    "totalElements": 1,
    "totalPages": 1,
    "hasNext": false
  }
}
```

삭제된 댓글은 deleted: true, content: "삭제된 댓글입니다.", writer: null로 내려준다. 숨김 댓글은 "관리자에 의해 숨겨진 댓글입니다."로 내려준다.

POST /api/posts/{postId}/comments · 회원 — Request: { "content": "...", "parentId": null } (1,000자 이하). 응답 201 { "commentId": 9 }. 대댓글에 답글을 달면 400 REPLY_DEPTH_EXCEEDED, 발행 글이 아니면 404 POST_NOT_FOUND.

### 5.9 \[API-203\] 댓글 수정 · \[API-204\] 댓글 삭제

| API                              | 권한                          | Request                      | 오류                                 |
|----------------------------------|-------------------------------|------------------------------|--------------------------------------|
| PATCH /api/comments/{commentId}  | 댓글 작성자                   | { "content": "수정한 내용" } | 403 FORBIDDEN, 404 COMMENT_NOT_FOUND |
| DELETE /api/comments/{commentId} | 댓글 작성자, 글 작성자, ADMIN | 없음                         | 403 FORBIDDEN, 404 COMMENT_NOT_FOUND |

### 5.10 \[API-303\] 이미지 업로드

POST /api/files/images · 회원 · multipart/form-data, 파트 이름 file (1개)

응답 201 { "fileId": 14, "url": "http://localhost:8080/files/9b1c...e2.png" }

오류: 400 FILE_TYPE_NOT_ALLOWED (JPG·PNG·GIF·WEBP만), 400 FILE_SIZE_EXCEEDED (5MB)

### 5.11 \[API-304\] 신고하기

POST /api/reports · 회원

Request:

```json
{
  "targetType": "COMMENT",
  "targetId": 7,
  "reasonType": "SPAM",
  "reasonDetail": "홍보 링크 반복"
}
```

응답 201 { "reportId": 3 }. 오류: 409 ALREADY_REPORTED, 404 POST_NOT_FOUND / COMMENT_NOT_FOUND

### 5.12 \[API-015\] 작성자 신청 · \[API-404~405\] 신청 처리

| API                                                     | Request                                               | 응답 data                                                    | 오류                                                    |
|---------------------------------------------------------|-------------------------------------------------------|--------------------------------------------------------------|---------------------------------------------------------|
| POST /api/members/me/writer-application (USER)          | { "reason": "Spring 학습 기록을 공유하고 싶습니다." } | { "status": "PENDING" }                                      | 409 ALREADY_APPLIED, 403 FORBIDDEN (이미 작성자·관리자) |
| GET /api/admin/writer-applications (ADMIN)              | 쿼리: status(기본 PENDING), page, size                | content\[\]: memberId, username, nickname, reason, appliedAt |                                                         |
| PATCH /api/admin/writer-applications/{memberId} (ADMIN) | { "approved": true }                                  | { "memberId": 5, "role": "WRITER", "status": "APPROVED" }    | 404 MEMBER_NOT_FOUND, 409 (대기 중인 신청 없음)         |

### 5.13 \[API-401~403\] 회원 관리

| API                                        | Request / 쿼리                                          | 설명                                                                                   |
|--------------------------------------------|---------------------------------------------------------|----------------------------------------------------------------------------------------|
| GET /api/admin/members                     | keyword(이메일·아이디·닉네임), role, status, page, size | content\[\]: memberId, email, username, nickname, role, status, createdAt, lastLoginAt |
| PATCH /api/admin/members/{memberId}/role   | { "role": "USER" }                                      | 작성자 권한 회수 등. 자기 자신의 역할은 변경 불가 (403)                                |
| PATCH /api/admin/members/{memberId}/status | { "status": "SUSPENDED", "reason": "스팸 게시" }        | 정지·해제(ACTIVE). 정지된 회원은 로그인 불가                                           |

### 5.14 \[API-406~408\] 카테고리 관리

| API                                       | Request                                                 | 오류                                                           |
|-------------------------------------------|---------------------------------------------------------|----------------------------------------------------------------|
| POST /api/admin/categories                | { "name": "백엔드", "slug": "backend", "sortOrder": 1 } | 409 (이름·slug 중복)                                           |
| PUT /api/admin/categories/{categoryId}    | { "name", "slug", "sortOrder", "useYn" }                | 404 CATEGORY_NOT_FOUND                                         |
| DELETE /api/admin/categories/{categoryId} | 없음                                                    | 409 CATEGORY_IN_USE (글이 있으면 삭제 대신 useYn = N으로 수정) |

### 5.15 \[API-409~412\] 신고 처리 · 숨김

| API                                          | Request                                            | 설명                                                                                                                                                                          |
|----------------------------------------------|----------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| GET /api/admin/reports                       | status(기본 PENDING), targetType, page, size       | content\[\]: reportId, targetType, targetId, targetPreview(제목 또는 댓글 앞부분), reasonType, reasonDetail, reporterUsername, reportCount(같은 대상 누적 신고 수), createdAt |
| PATCH /api/admin/reports/{reportId}          | { "action": "ACCEPT" } 또는 { "action": "REJECT" } | ACCEPT면 대상 숨김 + 같은 대상의 대기 중 신고를 모두 ACCEPTED로 처리                                                                                                          |
| PATCH /api/admin/posts/{postId}/hidden       | { "hidden": true }                                 | 신고와 관계없이 직접 숨김·해제                                                                                                                                                |
| PATCH /api/admin/comments/{commentId}/hidden | { "hidden": true }                                 |                                                                                                                                                                               |

### 5.16 나머지 조회 API 응답 요약

| API                                               | 응답 data                                                                          |
|---------------------------------------------------|------------------------------------------------------------------------------------|
| GET /api/auth/availability?email= 또는 ?username= | { "available": true }                                                              |
| GET /api/members/me                               | memberId, email, username, nickname, bio, profileImageUrl, role, writerApplyStatus |
| PATCH /api/members/me                             | Request { nickname, bio, profileImageUrl } → 수정된 내 정보                        |
| PATCH /api/members/me/password                    | Request { currentPassword, newPassword }. 현재 비밀번호가 틀리면 400 INVALID_INPUT |
| DELETE /api/members/me                            | Request { password }. 탈퇴 후 토큰은 클라이언트에서 삭제                           |
| GET /api/members/me/posts?status=                 | 피드 항목 + status, hidden, createdAt. 임시저장·비공개 포함                        |
| GET /api/members/me/bookmarks                     | 피드 항목 형태 + bookmarkedAt (북마크한 최신순)                                    |
| GET /api/blogs/{username}                         | username, nickname, bio, profileImageUrl, postCount, tags\[{ name, count }\]       |
| GET /api/blogs/{username}/posts?tag=              | 피드 항목 형태, 그 작성자의 발행 글만                                              |
| GET /api/categories                               | \[{ categoryId, name, slug }\] (useYn = Y, sortOrder 순)                           |
| GET /api/tags/popular?limit=20                    | \[{ name, postCount }\] (발행 글 기준 사용 수 내림차순)                            |

### 5.17 \[API-018\] 작성자 통계

GET /api/members/me/stats · WRITER

| 파라미터 | 타입   | 기본값 | 설명                              |
|----------|--------|--------|-----------------------------------|
| period   | String | week   | week(최근 7일) / month(최근 30일) |

```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공했습니다.",
  "data": {
    "period": "week",
    "summary": {
      "postCount": 8,
      "totalViews": 1240,
      "totalLikes": 96,
      "totalComments": 31
    },
    "daily": [
      {
        "date": "2026-11-27",
        "views": 120,
        "likes": 8
      },
      {
        "date": "2026-11-28",
        "views": 0,
        "likes": 0
      }
    ],
    "topPosts": [
      {
        "postId": 31,
        "title": "JPA N+1 문제, fetch join으로 해결하기",
        "views": 240,
        "likes": 12
      }
    ]
  }
}
```

본인이 쓴 발행 글이 대상이다. daily는 기간의 모든 날짜를 포함하고 데이터가 없는 날은 0으로 채운다. topPosts는 기간 안 조회수 상위 5개다. 오류: 403 FORBIDDEN (작성자가 아님)

### 5.18 \[API-111\] 같은 카테고리의 글

GET /api/posts/{postId}/related?limit=4 · 전체

응답 data는 피드 항목(API-101 content 항목)과 같은 형태의 배열이다. 현재 글과 같은 카테고리의 발행 글을 최신순으로 limit개(기본 4, 최대 10) 준다. 현재 글·숨김·삭제 글은 빼고, 카테고리가 없는 글이면 빈 배열을 준다. 심화 프로젝트에서 같은 URI와 응답 형식을 유지한 채 추천 결과로 교체한다. 오류: 404 POST_NOT_FOUND

### 5.19 \[API-413\] 신고 상세 (원문 보기)

GET /api/admin/reports/{reportId} · ADMIN

| 응답 필드            | 타입         | 설명                                                                                                                                          |
|----------------------|--------------|-----------------------------------------------------------------------------------------------------------------------------------------------|
| reportId, status     | Long, String | 신고 ID, 처리 상태                                                                                                                            |
| targetType, targetId | String, Long | 대상 구분, 대상 ID                                                                                                                            |
| target               | Object       | 대상 원문: title(글일 때), content(본문 또는 댓글 내용), writerUsername, hidden, deleted, createdAt. 숨김·삭제된 대상도 관리자에게는 보여준다 |
| reports\[\]          | Array        | 같은 대상에 들어온 신고 전체: reporterUsername, reasonType, reasonDetail, createdAt                                                           |

오류: 404 (신고 없음)

### 5.20 \[API-414\] 카테고리 순서 변경

PATCH /api/admin/categories/order · ADMIN

Request:

```json
{
  "categoryIds": [
    1,
    3,
    2,
    4,
    5,
    6,
    7
  ]
}
```

화면의 ↑↓ 버튼으로 바꾼 전체 순서를 그대로 보내면, 보낸 순서대로 SORT_ORDER를 1부터 다시 매긴다. 응답 data는 API-301과 같은 카테고리 목록이다. 오류: 400 INVALID_INPUT (빠졌거나 중복된 ID), 404 CATEGORY_NOT_FOUND

## 6. 테스트 시나리오 (Postman · 통합 테스트 기준)

| No  | 시나리오                                                     | 확인할 것                                |
|-----|--------------------------------------------------------------|------------------------------------------|
| 1   | 회원가입 → 로그인 → 작성자 신청 → (admin) 승인 → 다시 로그인 | 토큰의 role이 WRITER로 바뀜              |
| 2   | (writer1) 임시저장 → 발행 → (user1) 피드에서 확인            | 임시저장 단계에서는 피드·상세 404        |
| 3   | (user1) 댓글 → (writer1) 대댓글 → 목록 조회                  | replies 계층, 대댓글의 답글은 400        |
| 4   | (writer2)가 writer1의 글 수정 시도                           | 403 FORBIDDEN                            |
| 5   | (user1) 글 작성 시도                                         | 403 FORBIDDEN                            |
| 6   | 같은 글 좋아요 두 번                                         | 두 번째는 409 ALREADY_LIKED, likeCount 1 |
| 7   | 같은 회원이 같은 글 상세를 3번 조회                          | viewCount 1만 증가                       |
| 8   | (user1) 댓글 신고 → (admin) ACCEPT                           | 댓글이 숨김 문구로 바뀜                  |
| 9   | 토큰 없이 POST /api/posts                                    | 401 UNAUTHORIZED, 공통 응답 형식         |

## 7. 검토 및 승인

| 구분 | 이름 | 서명 | 일자 |
|------|------|------|------|
| 작성 |      |      |      |
| 검토 |      |      |      |
| 승인 |      |      |      |
