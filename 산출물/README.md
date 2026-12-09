# DevLog

> 개발자 기술 블로그 (velog 스타일) 백엔드 프로젝트
> p-tech 백엔드 과정 3회차 2조 · 프로젝트 2 (블로그 관리 시스템)

개발자가 배운 내용과 문제 해결 과정을 글로 기록하고 공유하는 기술 블로그입니다.
일반 회원은 글을 읽고 댓글·좋아요·북마크를 남기고, 관리자 승인을 받은 작성자는 자신의 블로그에 글을 발행합니다.

---

## 목차
1. [기술 스택](#1-기술-스택)
2. [실행 방법](#2-실행-방법)
3. [주요 주소](#3-주요-주소)
4. [프로젝트 구조](#4-프로젝트-구조)
5. [협업 규칙](#5-협업-규칙)
   - [브랜치 전략](#51-브랜치-전략)
   - [커밋 메시지](#52-커밋-메시지)
   - [작업 순서 (이슈 → 브랜치 → PR)](#53-작업-순서-이슈--브랜치--pr)
   - [코드 규칙](#54-코드-규칙)
6. [산출물](#6-산출물)

---

## 1. 기술 스택

| 구분 | 기술 |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.1.3 (Gradle-Groovy, 내장 Tomcat) |
| ORM | Spring Data JPA (Hibernate) |
| Security | Spring Security, JWT (jjwt 0.12.6) |
| DB | MySQL 8.4 (Docker) |
| View | Thymeleaf |
| API 문서 | springdoc-openapi 3.1.1 (Swagger UI) |
| Test | JUnit5, Spring Boot Test |
| Etc | Lombok, Validation, Devtools |
| 협업 | GitHub (Issues, Projects, PR), Notion, Figma |

---

## 2. 실행 방법

### 사전 준비
- JDK 21
- Eclipse (STS) 또는 IntelliJ
- [Docker Desktop](https://www.docker.com/products/docker-desktop/)
  - Windows는 처음 한 번 **가상 머신 플랫폼** 기능을 켜야 합니다.
    관리자 PowerShell에서 실행 후 **재부팅**
    ```powershell
    Enable-WindowsOptionalFeature -Online -FeatureName VirtualMachinePlatform
    wsl --install --no-distribution
    ```

### ① 저장소 받기
```bash
git clone https://github.com/daehen1008/devlog.git
```
이클립스: `File → Import → Gradle → Existing Gradle Project` → 받은 폴더 선택

### ② `.env` 만들기
프로젝트 최상위의 `.env.example`을 복사해서 이름을 `.env`로 바꾸고 값을 채웁니다.
값은 팀 노션에 있습니다.
```properties
DB_USERNAME=
DB_PASSWORD=
DB_ROOT_PASSWORD=
```
> `.env`는 비밀번호가 들어 있어서 Git에 올리지 않습니다. (`.gitignore`에 등록됨)

### ③ MySQL 실행 (Docker)
Docker Desktop을 켜고 **Engine running**(초록색)이 되면, 프로젝트 폴더에서 실행합니다.
```bash
docker compose up -d
docker ps          # devlog-mysql 이 Up 이면 성공
```

### ④ 애플리케이션 실행
`DevlogApplication.java` 우클릭 → `Run As → Spring Boot App`
Console에 `Started DevlogApplication`이 나오면 성공입니다.

### 자주 쓰는 Docker 명령어
| 상황 | 명령어 |
|---|---|
| MySQL 켜기 | `docker compose up -d` |
| MySQL 끄기 (데이터 유지) | `docker compose stop` |
| 컨테이너 삭제 (데이터 유지) | `docker compose down` |
| 데이터까지 초기화 ⚠️ | `docker compose down -v` |

### DBeaver 접속
| 항목 | 값 |
|---|---|
| Host / Port | `localhost` / `3306` |
| Database | `devlog` |
| Username / Password | `.env`의 `DB_USERNAME` / `DB_PASSWORD` |
| Driver properties | `allowPublicKeyRetrieval=true`, `useSSL=false` |

> DB는 팀원마다 각자 PC에 따로 생깁니다. (데이터는 공유되지 않음)

### 자주 나는 오류
| 증상 | 해결 |
|---|---|
| `port is already allocated` (3306) | PC에 설치된 MySQL을 끄기 |
| `Access denied for user` | `.env` 값 확인. 처음 실행 후 비밀번호를 바꿨다면 `docker compose down -v` 후 다시 실행 |
| `Communications link failure` | MySQL이 아직 켜지는 중. 10~20초 뒤 다시 실행 |
| `Public Key Retrieval is not allowed` (DBeaver) | Driver properties 설정 확인 |

---

## 3. 주요 주소

| 구분 | 주소 |
|---|---|
| 메인 화면 | http://localhost:8080 |
| 관리자 화면 | http://localhost:8080/admin |
| Swagger (API 문서) | http://localhost:8080/swagger-ui.html |

# UI 프로토타입

Figma로 설계한 DevLog 화면과 ERD입니다.

- 🎨 **화면 설계 (Figma)**: [바로가기](https://www.figma.com/design/RFz5lDTLgfHdZzlwsiKhCw/%EA%B0%9C%EB%B0%9C%EC%9E%90-%EA%B8%B0%EC%88%A0-%EB%B8%94%EB%A1%9C%EA%B7%B8?node-id=40-2)
- 🗂 **ERD (FigJam)**: [바로가기](https://www.figma.com/board/xPy2TvTHYejo5UC6RkIp2f/DevLog-ERD--%EA%B0%9C%EB%B0%9C%EC%9E%90-%EA%B8%B0%EC%88%A0-%EB%B8%94%EB%A1%9C%EA%B7%B8-?node-id=0-1)

### 화면 목록

| ID | 화면 | 주소 | 비고 |
|---|---|---|---|
| U-01 | 메인 피드 | `/` | 최신·인기, 카테고리 탭, 인기 태그 |
| U-02 | 글 상세 | `/posts/{postId}` | 댓글·좋아요·북마크·신고 |
| U-03 | 블로그 페이지 | `/@{username}` | 작성자 프로필, 글 목록 |
| U-04 | 글쓰기 | `/write`, `/write/{postId}` | 마크다운 에디터, 임시저장·발행 |
| U-05 | 내 글 관리 | `/my/posts` | 상태별 목록 |
| U-06 | 로그인·회원가입 | `/login` | 중복 확인 |
| U-07 | 마이페이지 | `/mypage` | 북마크, 작성자 신청 |
| U-08 | 작성자 통계 | `/my/stats` | Figma 추가 예정 |
| A-01 | 회원 관리 | `/admin/members` | |
| A-02 | 작성자 신청 관리 | `/admin/writer-applications` | |
| A-03 | 신고 관리 | `/admin/reports` | |
| A-04 | 카테고리 관리 | `/admin/categories` | |

---

## 4. 프로젝트 구조

```
src/main/java/com/ptech/devlog
├── global                  # 모든 도메인이 같이 쓰는 코드
│   ├── config              # SecurityConfig, SwaggerConfig
│   ├── exception           # ErrorCode, BusinessException, GlobalExceptionHandler
│   └── response            # ApiResponse, PageResponse
├── member                  # 회원·인증·블로그 (API-001~022)
├── post                    # 게시글 (API-101~106, 111)
├── reaction                # 좋아요·북마크 (API-107~110)
├── comment                 # 댓글 (API-201~204)
├── category                # 카테고리 (API-301)
├── tag                     # 태그 (API-302)
├── file                    # 이미지 업로드 (API-303)
├── report                  # 신고 (API-304)
├── stats                   # 작성자 통계 (API-018)
├── admin                   # 관리자 API (API-401~414)
└── web                     # 화면(Thymeleaf) 컨트롤러

각 도메인 안의 구성
├── controller              # REST API (요청 받고 응답만)
├── service                 # 비즈니스 로직, @Transactional
├── repository              # DB 접근 (JpaRepository)
├── entity                  # JPA 엔티티, Enum
└── dto                     # 요청·응답 객체 (record)

src/main/resources
├── templates               # Thymeleaf 화면 (layout, user, admin)
├── static                  # css, js
└── application.yaml        # 설정 (DB 계정은 .env에서 읽음)
```

### 공통 응답 형식
모든 API는 아래 형식으로 응답합니다.
```json
{
  "success": true,
  "code": "SUCCESS",
  "message": "요청이 성공했습니다.",
  "data": { }
}
```
오류는 서비스에서 `throw new BusinessException(ErrorCode.POST_NOT_FOUND);`처럼 던지면
`GlobalExceptionHandler`가 같은 형식으로 바꿔 줍니다. 오류 코드는 `ErrorCode` Enum에 있습니다.

---

## 5. 협업 규칙

### 5.1 브랜치 전략

```
main        ← 완성본 (발표·배포용). 직접 push 금지
 └ develop  ← 개발 통합 브랜치. 기능 브랜치를 PR로 합침
    ├ feature/12-post-feed
    ├ feature/31-comment-create
    └ fix/45-comment-delete
```

| 브랜치 | 용도 | 이름 규칙 |
|---|---|---|
| `main` | 완성본 | - |
| `develop` | 개발 통합 | - |
| `feature/*` | 기능 개발 | `feature/이슈번호-기능이름` |
| `fix/*` | 버그 수정 | `fix/이슈번호-내용` |
| `docs/*` | 문서 작업 | `docs/이슈번호-내용` |

- 기능 브랜치는 항상 **최신 `develop`에서** 만듭니다.
- 기능 이름은 영어 소문자와 `-`로 씁니다. (예: `feature/12-post-feed`)

### 5.2 커밋 메시지

**형식**
```
타입: 요약 (#이슈번호)

- 상세 내용 (선택)
```

**예시**
```
feat: 피드 목록 조회 API 구현 (#12)

- 카테고리·태그·키워드 필터
- 최신순 / 인기순 정렬
```

**타입**
| 타입 | 언제 쓰나 | 예시 |
|---|---|---|
| `feat` | 새 기능 추가 | `feat: 댓글 작성 API 구현 (#31)` |
| `fix` | 버그 수정 | `fix: 대댓글이 있는 댓글 삭제 오류 수정 (#45)` |
| `refactor` | 동작은 같고 코드만 개선 | `refactor: PostService 중복 코드 정리 (#50)` |
| `test` | 테스트 코드 추가·수정 | `test: 게시글 작성 단위 테스트 추가 (#12)` |
| `docs` | 문서, README, 주석 | `docs: README 실행 방법 추가 (#54)` |
| `style` | 포맷, 들여쓰기 등 (로직 변경 없음) | `style: 코드 포맷 정리` |
| `chore` | 설정, 빌드, 의존성, 환경 세팅 | `chore: 프로젝트 초기 세팅 (#53)` |
| `perf` | 성능 개선 (인덱스, 쿼리, 캐시) | `perf: 피드 조회 인덱스 추가 (#60)` |

**규칙**
- 요약은 한국어로, 50자 이내, 끝에 마침표 없이
- 하나의 커밋에는 하나의 작업만 (여러 기능을 한 번에 커밋하지 않기)
- 커밋 전에 실행해서 오류가 없는지 확인
- `.env`, `bin/`, `build/`는 커밋하지 않기

### 5.3 작업 순서 (이슈 → 브랜치 → PR)

1. **이슈 확인**: GitHub Issues에서 내 작업 이슈 확인 (API 하나 = 이슈 하나)
   - Assignees에 본인, Projects 보드 Status를 `진행 중`으로
2. **브랜치 생성**: 최신 `develop`에서 브랜치 만들기
   ```bash
   git switch develop
   git pull origin develop
   git switch -c feature/12-post-feed
   ```
   이클립스: `Team → Pull` → `Team → Switch To → New Branch`
3. **개발 & 커밋**: 커밋 메시지 규칙대로, 작은 단위로 자주 커밋
4. **Push**
   ```bash
   git push origin feature/12-post-feed
   ```
5. **PR 생성**: GitHub에서 `feature/12-post-feed` → `develop`으로 Pull Request
   - 제목: `[feat] 피드 목록 조회 API 구현 (#12)`
   - 본문에 `Closes #12` 를 쓰면 합쳐질 때 이슈가 자동으로 닫힘
   - 리뷰어: 팀원 1명 이상 지정
6. **리뷰 & Merge**: 승인 1명 이상 받으면 Merge, 다 쓴 브랜치는 삭제

**PR 본문 양식**
```markdown
## 작업 내용
- 피드 목록 조회 API (GET /api/posts)

## 확인 방법
- Swagger에서 GET /api/posts?sort=latest 호출

## 참고 사항
- 

Closes #12
```

### 5.4 코드 규칙

**컨트롤러 구현 방법** (뼈대가 이미 만들어져 있음)
1. 맡은 API의 컨트롤러 메서드를 찾기 (Swagger 이름과 주석에 `[API-번호]` 표시)
2. 메서드 안의 `TODO` 줄에 적힌 서비스 메서드를 Service에 구현
3. `return ApiResponse.ok(null);` 을 실제 결과로 바꾸기
```java
// TODO [API-101] return ApiResponse.ok(postService.getFeed(sort, period, category, tag, keyword, page, size));
return ApiResponse.ok(null);
```

**규칙**
| 항목 | 규칙 |
|---|---|
| 응답 | 모든 API는 `ApiResponse`로 감싸서 반환 |
| 예외 | `throw new BusinessException(ErrorCode.XXX)` 사용 (새 오류는 `ErrorCode`에 추가) |
| DTO | 요청·응답은 DTO(record) 사용, 엔티티를 그대로 반환하지 않기 |
| 검증 | 요청 DTO에 `@Valid` + 검증 어노테이션 |
| 트랜잭션 | Service 클래스에 `@Transactional(readOnly = true)`, 저장·수정·삭제 메서드에만 `@Transactional` |
| 연관관계 | `@ManyToOne(fetch = LAZY)` 기본, `@ManyToMany` 쓰지 않기 (연결 엔티티 사용) |
| 페이징 | 페이지 번호는 1부터 (`PageResponse` 사용) |
| 이름 | 클래스 `PascalCase`, 메서드·변수 `camelCase`, 상수 `UPPER_SNAKE_CASE`, URL은 소문자 복수형 |

---

## 6. 산출물

| 문서 | 위치 |
|---|---|
| 요구사항 명세서 | [01_요구사항_명세서.md](./01_설계_문서/01_요구사항_명세서.md) |
| ERD 설계서 | [02_ERD_설계서.md](./01_설계_문서/02_ERD_설계서.md) |
| API 설계서 | [03_API_설계서.md](./01_설계_문서/03_API_설계서.md) |
| API별 테스트 가이드 | [04_API별_테스트_가이드.md](./01_설계_문서/04_API별_테스트_가이드.md) |
| 설계 문서 폴더 | [산출물 / 01_설계_문서](https://github.com/daehen1008/devlog/tree/develop/%EC%82%B0%EC%B6%9C%EB%AC%BC/01_%EC%84%A4%EA%B3%84_%EB%AC%B8%EC%84%9C) |
| 화면 설계 (프로토타입) | [Figma](https://www.figma.com/design/RFz5lDTLgfHdZzlwsiKhCw/%EA%B0%9C%EB%B0%9C%EC%9E%90-%EA%B8%B0%EC%88%A0-%EB%B8%94%EB%A1%9C%EA%B7%B8?node-id=40-2) · [산출물 / 02_UI_프로토타입](./02_UI_프로토타입) |
| ERD (그림) | [FigJam](https://www.figma.com/board/xPy2TvTHYejo5UC6RkIp2f/DevLog-ERD--%EA%B0%9C%EB%B0%9C%EC%9E%90-%EA%B8%B0%EC%88%A0-%EB%B8%94%EB%A1%9C%EA%B7%B8-?node-id=0-1) |
| 발표 자료 | [산출물 / 03_발표자료](./03_발표자료) |
| 회의록·일일 보고 | [팀 노션](https://app.notion.com/p/2-42a9e3e335cc8083a57cc5b97027e36b) |

---

## 팀원

| 이름 | 역할 | GitHub |
|---|---|---|
| 김대현 | 팀장 | [@daehen1008](https://github.com/daehen1008) |
| 김재익 | 부팀장 | [@md_xcstasy](https://github.com/kji501282) |
| 이창호 | 팀원 | [@ideun._.](https://github.com/ideun77) |
| 김재원 | 팀원 | [@link9205](https://github.com/Link159123)159123 |
