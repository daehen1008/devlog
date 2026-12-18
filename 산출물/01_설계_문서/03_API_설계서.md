# API 설계서 — DevLog (개발자 기술 블로그 플랫폼)

작성일: 2026-12-03

> 기본 프로젝트 API 37개입니다 (v1.2에서 팀원 감소로 46개 → 35개로 축소, v1.3에서 회원 역할 변경 제외로 34개, v1.4에서 관리자 카테고리 목록 추가로 35개, v1.5에서 관리자 글 목록 추가로 36개, v1.7에서 관리자 댓글 목록 추가로 37개, 제외 목록은 4.1 참고). 이 문서는 구현 전 설계 기준이고, 구현하면서 springdoc-openapi(Swagger)로 같은 내용을 자동 문서화합니다. 요구사항 ID와 테이블은 요구사항 명세서 v1.6·ERD 설계서 v1.5를 따릅니다.

## 문서 정보

| 항목       | 내용                                      |
|------------|-------------------------------------------|
| 프로젝트명 | DevLog — 개발자 기술 블로그 플랫폼 (가칭) |
| 문서 버전  | v1.7                                      |
| 작성자     | \[이름\]                                  |
| 검토자     | \[팀원\]                                  |
| 관련 문서  | 요구사항 명세서 v1.7, ERD 설계서 v1.6     |

### 개정 이력

| 버전 | 일자       | 변경 내용                                                                                                         | 작성자   |
|------|------------|-------------------------------------------------------------------------------------------------------------------|----------|
| v1.0 | 2026-12-03 | 개발자 기술 블로그 주제로 최초 작성                                                                               | \[이름\] |
| v1.1 | 2026-12-03 | API-018 작성자 통계, API-111 같은 카테고리의 글, API-413 신고 상세, API-414 카테고리 순서 변경 추가 (42개 → 46개) | \[이름\] |
| v1.2 | 2026-12-09 | 팀원 감소(5명 → 4명)에 따라 기본 범위를 API 46개 → 35개로 축소. API-017·018·022·111·302·303·304·409·410·413·414 제외, 블로그 글 목록(API-022)은 피드(API-101)의 username 조건으로 통합 | 김대현 |
| v1.3 | 2026-12-10 | 회원 역할 변경(API-402) 제외 (35개 → 34개). 작성자 신청 승인(API-405)과 기능이 겹치고 역할·신청 상태가 어긋날 수 있어, 작성자 지정은 API-405로 일원화 | 김대현 |
| v1.4 | 2026-12-11 | 관리자 카테고리 목록(API-415) 추가 (34개 → 35개). API-301은 사용 중(useYn = Y)인 카테고리만 내려주므로, 관리자 화면(A-04)에서 사용 중지(N) 카테고리까지 보고 다시 켜거나 수정할 수 있도록 관리자 전용 전체 목록을 둠 | 김대현 |
| v1.5 | 2026-12-17 | 관리자 글 목록(API-416) 추가 (35개 → 36개). 피드(API-101)는 숨김 글을 내려주지 않으므로, 콘텐츠 관리 화면(A-03)에서 숨김 글까지 조회·검색하고 숨김·해제할 수 있도록 관리자 전용 목록을 둠 (삭제된 글은 제외) | 김대현 |
| v1.6 | 2026-12-17 | 미정 사항 확정: 삭제된 댓글 수정 시 404(API-203), 댓글 삭제 시 COMMENT_CNT 1 감소(API-204), 회원 정지 사유 제외(API-403). 구현 내용 반영: 오류 코드 이름 추가(API-405~407), 글 삭제(API-105·106)·카테고리 삭제(API-408) 기준, 요청마다 회원을 조회하는 인증 방식과 이유. API 개수 변경 없음 | 김대현 |
| v1.7 | 2026-12-18 | 관리자 댓글 목록(API-417) 추가 (36개 → 37개). 콘텐츠 관리 화면(A-03)의 댓글 탭에서 모든 글의 댓글을 숨김 댓글까지 조회·검색하고 숨김·해제할 수 있도록 관리자 전용 목록을 둠 (삭제된 댓글은 제외) | 김대현 |

## 1. 기본 정보

| 항목            | 내용                                                            |
|-----------------|-----------------------------------------------------------------|
| Base URL (개발) | http://localhost:8080                                           |
| Swagger UI      | http://localhost:8080/swagger-ui/index.html                     |
| 데이터 형식     | JSON (UTF-8). 이미지 업로드만 multipart/form-data               |
| 인증            | JWT 액세스 토큰, 헤더 Authorization: Bearer {token}, 유효 1시간 |
| 권한 표기       | 전체(비회원 포함) / 회원(로그인) / WRITER / ADMIN / 본인        |

인증 처리 방식: 요청마다 토큰에서 회원 번호를 꺼내 DB에서 회원을 조회하고, ACTIVE 회원만 현재 ROLE로 인증한다. 토큰에 담긴 권한만 믿으면 정지(API-403)나 작성자 승인(API-405)이 토큰이 만료될 때까지(최대 1시간) 반영되지 않기 때문이다. 요청마다 조회가 한 번 늘어나는 대신 정지와 권한 변경이 바로 적용된다.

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
| 409  | ALREADY_APPLIED                      | 이미 작성자 신청이 접수되어 있습니다.        | 중복 신청                   |
| 409  | INVALID_POST_STATUS_TRANSITION       | 현재 상태에서 변경할 수 없습니다.            | 상태 전환 규칙 위반         |
| 409  | CATEGORY_IN_USE                      | 게시글이 있는 카테고리는 삭제할 수 없습니다. | 카테고리 삭제               |
| 409  | DUPLICATE_CATEGORY_NAME              | 이미 사용 중인 카테고리명입니다.             | 카테고리 등록·수정          |
| 409  | DUPLICATE_CATEGORY_SLUG              | 이미 사용 중인 slug입니다.                   | 카테고리 등록·수정          |
| 409  | WRITER_APPLY_NOT_PENDING             | 대기 중인 작성자 신청이 없습니다.            | 작성자 신청 승인·반려       |
| 500  | INTERNAL_ERROR                       | 서버 오류가 발생했습니다.                    | 예상하지 못한 오류          |

v1.2에서 이미지 업로드·신고 기능을 제외해 FILE_TYPE_NOT_ALLOWED, FILE_SIZE_EXCEEDED, ALREADY_REPORTED는 사용하지 않는다 (ErrorCode에는 남아 있음).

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
| API-021 | 블로그 | 블로그 정보             | GET    | /api/blogs/{username}                     | 전체                       | FR-205   |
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
| API-201 | 댓글   | 댓글 목록               | GET    | /api/posts/{postId}/comments              | 전체                       | FR-401   |
| API-202 | 댓글   | 댓글 작성               | POST   | /api/posts/{postId}/comments              | 회원                       | FR-402   |
| API-203 | 댓글   | 댓글 수정               | PATCH  | /api/comments/{commentId}                 | 본인                       | FR-403   |
| API-204 | 댓글   | 댓글 삭제               | DELETE | /api/comments/{commentId}                 | 본인 / 글 작성자 / ADMIN   | FR-404   |
| API-301 | 분류   | 카테고리 목록           | GET    | /api/categories                           | 전체                       | FR-501   |
| API-401 | 관리자 | 회원 목록               | GET    | /api/admin/members                        | ADMIN                      | FR-801   |
| API-403 | 관리자 | 회원 정지·해제          | PATCH  | /api/admin/members/{memberId}/status      | ADMIN                      | FR-801   |
| API-404 | 관리자 | 작성자 신청 목록        | GET    | /api/admin/writer-applications            | ADMIN                      | FR-802   |
| API-405 | 관리자 | 작성자 신청 승인·반려   | PATCH  | /api/admin/writer-applications/{memberId} | ADMIN                      | FR-802   |
| API-415 | 관리자 | 카테고리 전체 목록      | GET    | /api/admin/categories                     | ADMIN                      | FR-804   |
| API-406 | 관리자 | 카테고리 등록           | POST   | /api/admin/categories                     | ADMIN                      | FR-804   |
| API-407 | 관리자 | 카테고리 수정           | PUT    | /api/admin/categories/{categoryId}        | ADMIN                      | FR-804   |
| API-408 | 관리자 | 카테고리 삭제           | DELETE | /api/admin/categories/{categoryId}        | ADMIN                      | FR-804   |
| API-416 | 관리자 | 글 목록                 | GET    | /api/admin/posts                          | ADMIN                      | FR-805   |
| API-417 | 관리자 | 댓글 목록               | GET    | /api/admin/comments                       | ADMIN                      | FR-805   |
| API-411 | 관리자 | 글 숨김·해제            | PATCH  | /api/admin/posts/{postId}/hidden          | ADMIN                      | FR-805   |
| API-412 | 관리자 | 댓글 숨김·해제          | PATCH  | /api/admin/comments/{commentId}/hidden    | ADMIN                      | FR-805   |

### 4.1 기본 범위 제외 API (v1.2)

| API ID  | 기능 | Method | URI | 제외 이유 |
|---------|------|--------|-----|-----------|
| API-017 | 내 북마크 목록 | GET | /api/members/me/bookmarks | 북마크 저장·취소(API-109·110)는 유지, 목록만 제외 |
| API-018 | 작성자 통계 | GET | /api/members/me/stats | 집계 쿼리 부담. 성능 개선 비교는 피드 조회로 대체 |
| API-022 | 블로그 글 목록 | GET | /api/blogs/{username}/posts | API-101 피드에 username 조건으로 통합 |
| API-111 | 같은 카테고리의 글 | GET | /api/posts/{postId}/related | 심화 프로젝트에서 AI 추천 결과로 교체할 때 구현 |
| API-302 | 인기 태그 | GET | /api/tags/popular | 화면 부가 기능 |
| API-303 | 이미지 업로드 | POST | /api/files/images | 썸네일·프로필은 URL 문자열로 입력 |
| API-304 | 신고하기 | POST | /api/reports | 명세서 프로젝트 2 과업이 아님. 관리자 직접 숨김(API-411·412)으로 대체 |
| API-409 | 신고 목록 | GET | /api/admin/reports | 신고 제외에 따름 |
| API-410 | 신고 처리 | PATCH | /api/admin/reports/{reportId} | 신고 제외에 따름 |
| API-413 | 신고 상세 (원문 보기) | GET | /api/admin/reports/{reportId} | 신고 제외에 따름 |
| API-414 | 카테고리 순서 변경 | PATCH | /api/admin/categories/order | 카테고리 수정(API-407)의 sortOrder로 대체 |
| API-402 | 회원 역할 변경 (v1.3) | PATCH | /api/admin/members/{memberId}/role | 작성자 신청 승인(API-405)과 중복. 작성자 지정은 API-405로만, 문제 회원은 정지(API-403)로 처리 |

제외한 기능은 회고의 "다음에 시도할 점"과 심화 프로젝트 후보로 관리한다. 컨트롤러 뼈대에 남아 있는 해당 메서드는 정리 대상이다.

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
| username   | String  |        | 작성자 아이디. 블로그 페이지의 글 목록에 사용 (v1.2에서 API-022 통합) |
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
| thumbnailUrl | String     | N           |                    | 이미지 URL 문자열 (업로드 기능은 v1.2 제외)          |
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

API-105에 status = DELETED를 보내도 같은 전환 규칙으로 삭제되며, 어느 API로 삭제해도 DELETED_AT을 기록한다. 화면에서는 삭제에 API-106을 쓴다.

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

- 이미 삭제된 댓글을 수정하거나 삭제하면 404 COMMENT_NOT_FOUND를 반환한다.
- 삭제는 소프트 삭제(DELETED_YN = Y)다. 대댓글이 있으면 "삭제된 댓글입니다."로 남기고, 없으면 목록에서 제외한다.
- 삭제하면 글의 COMMENT_CNT를 1 줄인다(0 아래로는 내리지 않음). 대댓글이 남아 있어도 1만 줄이고, 대댓글은 그대로 댓글 수에 포함한다.

### 5.10 \[API-015\] 작성자 신청 · \[API-404~405\] 신청 처리

| API                                                     | Request                                               | 응답 data                                                    | 오류                                                    |
|---------------------------------------------------------|-------------------------------------------------------|--------------------------------------------------------------|---------------------------------------------------------|
| POST /api/members/me/writer-application (USER)          | { "reason": "Spring 학습 기록을 공유하고 싶습니다." } | { "status": "PENDING" }                                      | 409 ALREADY_APPLIED, 403 FORBIDDEN (이미 작성자·관리자) |
| GET /api/admin/writer-applications (ADMIN)              | 쿼리: status(기본 PENDING), page, size                | content\[\]: memberId, username, nickname, reason, appliedAt |                                                         |
| PATCH /api/admin/writer-applications/{memberId} (ADMIN) | { "approved": true }                                  | { "memberId": 5, "role": "WRITER", "status": "APPROVED" }    | 404 MEMBER_NOT_FOUND, 409 WRITER_APPLY_NOT_PENDING      |

### 5.11 \[API-401, 403\] 회원 관리

| API                                        | Request / 쿼리                                          | 설명                                                                                   |
|--------------------------------------------|---------------------------------------------------------|----------------------------------------------------------------------------------------|
| GET /api/admin/members                     | keyword(이메일·아이디·닉네임), role, status, page, size | content\[\]: memberId, email, username, nickname, role, status, createdAt, lastLoginAt |
| PATCH /api/admin/members/{memberId}/status | { "status": "SUSPENDED" }                               | 정지·해제(ACTIVE). 정지된 회원은 로그인 불가                                           |

정지 사유는 저장할 컬럼이 없어 받지 않는다. 필요해지면 MEMBER 컬럼과 함께 추가한다.

### 5.12 \[API-415, 406~408\] 카테고리 관리

| API                                       | Request                                                 | 오류                                                           |
|-------------------------------------------|---------------------------------------------------------|----------------------------------------------------------------|
| GET /api/admin/categories                 | 없음                                                    | 없음                                                           |
| POST /api/admin/categories                | { "name": "백엔드", "slug": "backend", "sortOrder": 1 } | 409 DUPLICATE_CATEGORY_NAME, 409 DUPLICATE_CATEGORY_SLUG       |
| PUT /api/admin/categories/{categoryId}    | { "name", "slug", "sortOrder", "useYn" }                | 404 CATEGORY_NOT_FOUND, 409 DUPLICATE_CATEGORY_NAME, 409 DUPLICATE_CATEGORY_SLUG |
| DELETE /api/admin/categories/{categoryId} | 없음                                                    | 409 CATEGORY_IN_USE (글이 있으면 삭제 대신 useYn = N으로 수정) |

GET /api/admin/categories(API-415)는 사용 여부와 관계없이 등록된 카테고리를 모두 sortOrder 순으로 반환한다. 응답 data는 \[{ categoryId, name, slug, sortOrder, useYn }\]이다. 사용 중인 카테고리만 필요한 화면(피드 탭, 글쓰기)은 API-301을 쓴다.

DELETE(API-408)에서 "글이 있음"은 삭제된 글(status = DELETED)까지 포함해 판단한다. 소프트 삭제된 글도 CATEGORY_ID를 계속 참조해 카테고리를 지우면 FK 오류가 나기 때문이다. 그래서 관리자 목록의 글 수(삭제된 글 제외)가 0이어도 409가 나올 수 있다.

### 5.13 \[API-416~417, 411~412\] 콘텐츠 관리 (글·댓글 목록, 글·댓글 숨김)

| API                                          | Request                                            | 설명                                                                                                                                                                          |
|----------------------------------------------|----------------------------------------------------|-------------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| GET /api/admin/posts                         | 쿼리: keyword(제목·본문), page, size               | 글 목록 조회. 아래 설명 참고 |
| GET /api/admin/comments                      | 쿼리: keyword(댓글 내용), page, size               | 댓글 목록 조회. 아래 설명 참고 |
| PATCH /api/admin/posts/{postId}/hidden       | { "hidden": true }                                 | 관리자가 직접 숨김·해제                                                                                                                                                      |
| PATCH /api/admin/comments/{commentId}/hidden | { "hidden": true }                                 |                                                                                                                                                                               |

GET /api/admin/posts(API-416)는 관리자 콘텐츠 관리 화면(A-03)의 글 목록이다.

| 쿼리       | 타입    | 기본값 | 설명                                                              |
|------------|---------|--------|-------------------------------------------------------------------|
| keyword    | String  |        | 제목·본문 검색. 없거나 공백이면 전체 조회                         |
| page, size | Integer | 1, 10  | 2.2 공통 페이징 규칙 (size 최대 50)                               |

- 삭제된 글(status = DELETED)은 제외하고, 숨김 글(hidden = true)은 포함한다. 피드(API-101)는 숨김 글을 내려주지 않아 관리자 화면에서 숨김을 해제할 수 없으므로 전용 목록을 둔다.
- 최신 작성일 순(createdAt 내림차순, 같으면 postId 내림차순)으로 정렬한다.
- 응답 data는 2.2 페이징 형식이고, content\[\]는 { postId, title, writerUsername, writerNickname, status, hidden, createdAt }이다. 본문은 내려주지 않는다.
- 오류: 401 UNAUTHORIZED(비로그인), 403 FORBIDDEN(ADMIN 아님)

GET /api/admin/comments(API-417)는 같은 화면(A-03)의 댓글 탭 목록이다.

| 쿼리       | 타입    | 기본값 | 설명                                                              |
|------------|---------|--------|-------------------------------------------------------------------|
| keyword    | String  |        | 댓글 내용 검색. 없거나 공백이면 전체 조회                         |
| page, size | Integer | 1, 10  | 2.2 공통 페이징 규칙 (size 최대 50)                               |

- 삭제된 댓글(deletedYn = Y)은 제외하고, 숨김 댓글(hidden = true)은 포함한다. 대댓글도 계층 없이 한 줄씩 내려준다.
- 댓글 목록(API-201)은 글 하나의 댓글만 내려주고 숨김 댓글은 내용을 숨김 문구로 바꾸므로, 모든 글의 댓글을 원래 내용으로 확인하는 전용 목록을 둔다.
- 최신 작성일 순(createdAt 내림차순, 같으면 commentId 내림차순)으로 정렬한다.
- 응답 data는 2.2 페이징 형식이고, content\[\]는 { commentId, postId, content, writerUsername, writerNickname, hidden, createdAt }이다.
- 오류: 401 UNAUTHORIZED(비로그인), 403 FORBIDDEN(ADMIN 아님)

### 5.14 나머지 조회 API 응답 요약

| API                                               | 응답 data                                                                          |
|---------------------------------------------------|------------------------------------------------------------------------------------|
| GET /api/auth/availability?email= 또는 ?username= | { "available": true }                                                              |
| GET /api/members/me                               | memberId, email, username, nickname, bio, profileImageUrl, role, writerApplyStatus |
| PATCH /api/members/me                             | Request { nickname, bio, profileImageUrl } → 수정된 내 정보                        |
| PATCH /api/members/me/password                    | Request { currentPassword, newPassword }. 현재 비밀번호가 틀리면 400 INVALID_INPUT |
| DELETE /api/members/me                            | Request { password }. 탈퇴 후 토큰은 클라이언트에서 삭제                           |
| GET /api/members/me/posts?status=                 | 피드 항목 + status, hidden, createdAt. 임시저장·비공개 포함                        |
| GET /api/blogs/{username}                         | username, nickname, bio, profileImageUrl, postCount, tags\[{ name, count }\]. 글 목록은 GET /api/posts?username= |
| GET /api/categories                               | \[{ categoryId, name, slug }\] (useYn = Y, sortOrder 순)                           |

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
| 8   | (user1) 댓글 작성 → (admin) 댓글 숨김 → 목록 조회            | 댓글이 숨김 문구로 바뀜                  |
| 9   | 토큰 없이 POST /api/posts                                    | 401 UNAUTHORIZED, 공통 응답 형식         |

## 7. 검토 및 승인

| 구분 | 이름 | 서명 | 일자 |
|------|------|------|------|
| 작성 |      |      |      |
| 검토 |      |      |      |
| 승인 |      |      |      |
