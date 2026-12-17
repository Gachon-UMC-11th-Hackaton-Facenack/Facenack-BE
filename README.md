# 🍪 Facenack-BE

> **"내 얼굴은 어떤 과자상일까?"**
> 웹캠으로 찍은 얼굴을 AI가 분석해 닮은 과자를 찾아 주고, 그 과자 콘셉트의 이미지를 만들어 주는 서비스

**Face + Snack = Facenack**

Gachon UMC 11th Hackathon · Backend Repository

<br>

## 📌 서비스 소개

강아지상, 고양이상처럼 얼굴을 무언가에 빗대는 놀이에서 출발했어요. Facenack은 얼굴을 **과자**에 빗대요.

1. 웹캠으로 얼굴을 찍으면
2. AI가 얼굴 분위기에 맞는 과자를 골라 주고
3. 과자마다 미리 정해 둔 프롬프트로 **나만의 과자 이미지**를 만들어 줘요.
4. 만든 이미지는 커뮤니티에 올려서 다른 사람들과 함께 즐길 수 있어요.

<br>

## ✨ 주요 기능

| 기능 | 설명 |
| --- | --- |
|  회원 | 회원가입, 로그인, 아이디·닉네임 중복 확인 |
|  얼굴 분석 | 웹캠으로 촬영한 얼굴을 AI가 분석해 닮은 과자를 매핑해요. |
|  이미지 생성 | 매핑된 과자의 프롬프트로 생성형 이미지를 만들어요. |
|  커뮤니티 | 생성한 이미지를 글과 함께 게시하고, 최신순·좋아요순으로 볼 수 있어요. |
|  댓글 | 게시글에 댓글을 달 수 있어요. |
| ️ 좋아요 | 게시글에 좋아요를 누르거나 취소할 수 있어요. |

>  얼굴 원본 사진은 서버에 저장하지 않고 분석과 생성이 끝나면 바로 폐기합니다.

<br>

## 👥 팀원

| 피치 | 리오 |         에코         |
| :---: | :---: |:------------------:|
| 나명준 | 이진서 |        이형진         |

<br>

## 🛠 기술 스택

| 분류 | 기술 |
| --- | --- |
| Language | Java 21 |
| Framework | Spring Boot 4.1, Spring Web MVC, Spring Validation |
| Database | MySQL, H2 (로컬/테스트) |
| ORM / Migration | Spring Data JPA, Flyway |
| Build | Gradle |
| Etc | Lombok |
| AI | <!-- 사용 모델/API 확정 후 작성 --> |
| Infra | <!-- 배포 환경 확정 후 작성 --> |

<br>

## 🗂 프로젝트 구조

도메인별로 패키지를 나누고, 여러 도메인이 함께 쓰는 코드는 `global`에 둬요.

```
src/main/java/org/example/facenack
├── domain
│   ├── member        # 회원
│   ├── snack         # 과자
│   ├── generation    # 얼굴 분석 + 이미지 생성
│   ├── post          # 게시글
│   ├── comment       # 댓글
│   └── like          # 좋아요
│       ├── controller
│       ├── service
│       ├── repository
│       ├── entity
│       └── dto
└── global
    ├── code          # BaseCode, SuccessCode, ErrorCode
    ├── common        # ApiResponse (공통 응답 포맷)
    ├── config        # 설정 클래스
    ├── entity        # BaseEntity (created_at, updated_at)
    └── exception     # CustomException, GlobalExceptionHandler

src/main/resources
└── db/migration      # Flyway 마이그레이션 SQL
```

<br>

## 🤝 협업 규칙

기여 규칙은 [CONTRIBUTING.md](CONTRIBUTING.md)를 참고하세요.

<br>

## 🚀 실행 방법

```bash
git clone https://github.com/Gachon-UMC-11th-Hackaton-Facenack/Facenack-BE.git
cd Facenack-BE
./gradlew bootRun
```

> DB 접속 정보 등 환경 변수는 팀 채널에서 공유해요. 비밀 값은 절대 커밋하지 않아요.

공통 환경 설정 PR #6과 커뮤니티 Entity PR #8은 develop에 병합되었으며, 현재 병합 작업에 포함되어 있어요.
기본 `local` 프로필은 H2 인메모리 DB, Hibernate `create-drop`, Flyway 비활성화를 사용해요.
운영에서는 `SPRING_PROFILES_ACTIVE=prod`와 `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`를 설정해 MySQL, Hibernate `validate`, Flyway를 사용해요.
서버 실행 시 아래 JWT 환경 변수도 설정해야 하며, 기본 빌드는 별도의 테스트 전용 H2 프로필로 검증해요.

### 테스트

기본 빌드 및 테스트는 MySQL 설치나 DB 환경 변수 없이 실행해요.
`test` 프로필의 H2 인메모리 DB에서 Hibernate가 스키마를 생성·삭제하며 Flyway는 실행하지 않아요.
서비스·MVC·DTO 테스트, 컨텍스트 로딩, H2 회원가입 및 닉네임 UNIQUE 검증을 포함해요.

```bash
./gradlew clean build
```

실제 MySQL 및 Flyway 검증은 별도 `mysqlIntegrationTest` 작업으로 실행해요.
기존 MySQL 통합 테스트 8개를 유지하며 `facenack_test` 데이터베이스와 해당 계정의 DDL/DML 권한이 필요해요.
다음은 Git Bash 기준이며, 비밀번호는 실행 시 입력해요.

```bash
(
  export DB_USERNAME='facenack_app'
  read -r -s -p '테스트 DB 비밀번호: ' DB_PASSWORD
  printf '\n'
  export DB_PASSWORD

  ./gradlew mysqlIntegrationTest
)
```

MySQL 테스트는 별도 source set과 `mysql-test` 프로필을 사용하며 접속 URL과 Flyway 대상 스키마를 `facenack_test`로 고정해요.
원본 V1, 닉네임 UNIQUE 추가 V2, 커뮤니티 스키마 변경 V3를 Flyway로 적용하고 Hibernate의 `validate`로 매핑을 검증해요. SQL을 H2용으로 수정하지 않아요.
테스트 데이터는 테스트별 트랜잭션 종료 시 롤백하며, DB 초기화나 기존 데이터 삭제를 하지 않아요.
기본 빌드는 MySQL 테스트를 실행하지 않으므로 전체 검증에는 두 명령을 모두 실행해야 해요. CI 설정은 이 PR에서 변경하지 않아요.

### 회원 API (Issue #3)

아래 회원가입 및 중복 확인 API는 인증 없이 호출할 수 있어요. 로그인 및 내 정보 조회는 아래 Issue #10 항목을 참고해요.

| API | 성공 응답 | 검증/중복 응답 |
| --- | --- | --- |
| `POST /api/members/signup` | HTTP 201, `COMMON201`, `data.memberId` | 입력 오류: HTTP 400, `COMMON400_1` / 아이디 중복: HTTP 409, `MEMBER409` / 닉네임 중복: HTTP 409, `MEMBER409_2` |
| `GET /api/members/check-login-id?loginId=...` | HTTP 200, `COMMON200`, `data.available` | 입력 오류: HTTP 400, `COMMON400_1` |
| `GET /api/members/check-nickname?nickname=...` | HTTP 200, `COMMON200`, `data.available` | 입력 오류: HTTP 400, `COMMON400_1` / 필수 파라미터 누락: HTTP 400, `COMMON400_3` |

아이디는 필수이며 영문 대소문자와 숫자만 사용해 4자 이상 12자 이하로 입력해요. 회원가입과 중복 확인에 같은 규칙을 적용해요.
닉네임은 필수이며 2자 이상 10자 이하로 입력해요. 한글을 허용하고 공백만 있는 값은 허용하지 않아요.
비밀번호는 필수이며 최소 8자, UTF-8 인코딩 기준 최대 72바이트예요. BCrypt로 해싱한 값만 저장해요.
아이디·닉네임 중복 확인은 사용 가능 여부만 알려주며 값을 예약하지 않아요. 닉네임 검증 및 비교 정책은 회원가입과 같아요.
회원가입 시 아이디와 닉네임 중복을 사전 확인해요. 둘 다 중복이면 아이디 중복을 먼저 응답해요.
DB의 `uk_member_login_id`, `uk_member_nickname` UNIQUE 제약조건 위반을 각각 `MEMBER409`, `MEMBER409_2`로 처리해요.
닉네임 UNIQUE는 엔티티에 선언하고 V2 마이그레이션으로 추가했어요. 각 MySQL DB에 Flyway로 V2를 적용한 후 동시 요청의 닉네임 중복을 DB에서 최종 차단해요.
기존 `login_id VARCHAR(50)`, `nickname VARCHAR(30)` 컬럼 길이와 V1 마이그레이션은 유지해요.
`passwordConfirm`은 필수이며 비밀번호와 같아야 해요. 두 비밀번호 원문은 DTO `toString()`에서 마스킹하고 확인값은 DB에 저장하지 않아요.
`ageOver14`, `termsAgreed`, `privacyAgreed`, `facePhotoAgreed`는 누락·null·false를 허용하지 않으며 모두 true여야 해요.
검증 실패 시 `COMMON400_1`의 `data`에 필드명별 오류 메시지를 반환해요. 동의 이력의 영구 저장은 이번 범위에 포함하지 않아요.
중복 확인에서 사용 가능/사용 중 모두 HTTP 200으로 응답하는 정책은 추후 팀 협의로 변경될 수 있어요.

```bash
curl -i -X POST 'http://localhost:8080/api/members/signup' \
  -H 'Content-Type: application/json' \
  --data '{"loginId":"facenack01","password":"password1234","passwordConfirm":"password1234","nickname":"과자왕","ageOver14":true,"termsAgreed":true,"privacyAgreed":true,"facePhotoAgreed":true}'

curl -i 'http://localhost:8080/api/members/check-login-id?loginId=facenack01'

curl -i --get 'http://localhost:8080/api/members/check-nickname' \
  --data-urlencode 'nickname=과자왕'
```

회원가입을 같은 아이디로 다시 요청하면 HTTP 409를 반환하고, 중복 확인은 `available: false`를 반환해요.

### 로그인 및 JWT 인증 (Issue #10)

| API | 요청 | 성공 응답 data |
| --- | --- | --- |
| `POST /api/auth/login` | `{"loginId":"facenack01","password":"password1234"}` | `memberId`, `nickname`, `accessToken` |
| `POST /api/auth/logout` | `Authorization: Bearer {accessToken}` | `null` |
| `GET /api/members/me` | `Authorization: Bearer {accessToken}` | `memberId`, `loginId`, `nickname` |

모두 성공 시 HTTP 200 / `COMMON200`을 반환해요. 아이디 또는 비밀번호가 다르면 HTTP 401 / `MEMBER401`을 반환해요.
인증이 없거나 JWT가 만료·변조된 경우 HTTP 401 / `COMMON401`, 권한이 부족하면 HTTP 403 / `COMMON403`을 반환해요.
Access Token은 HS256 서명, 발급자와 회원 ID 및 만료시간을 검증하며 발급 후 60분 동안 유효해요. 세션과 인증 쿠키는 사용하지 않아요.
로그아웃은 프론트엔드에서 토큰을 삭제하는 MVP 방식이에요. 서버는 기존 토큰을 무효화하지 않으며, 삭제 전 복사된 토큰도 만료 전까지 사용할 수 있어요.
Refresh Token, Redis 및 토큰 블랙리스트는 구현하지 않아요. 운영에서는 HTTPS를 사용하고 비밀번호·비밀키·토큰 원문을 로그에 남기지 마세요.

#### 환경 변수

- `JWT_SECRET`: 필수. 암호학적으로 무작위 생성한 최소 32바이트 키를 Base64로 인코딩한 값이에요. 운영 기본값은 없으며 누락·형식 오류·짧은 키는 서버 시작을 실패시켜요.
- `CORS_ALLOWED_ORIGINS`: 프론트엔드 Origin을 쉼표로 구분해 명시해요. 미설정이면 교차 Origin 요청을 허용하지 않으며 와일드카드는 금지해요. Bearer 헤더 방식이므로 쿠키 credentials는 허용하지 않아요.

Git Bash 개발용 예시예요. 키 생성 명령은 실제 비밀값을 저장소나 명령 이력에 직접 적지 않아요.

```bash
export JWT_SECRET="$(openssl rand -base64 32)"
export CORS_ALLOWED_ORIGINS='http://localhost:3000,http://localhost:5173'
./gradlew bootRun
```

운영 키는 비밀 관리 환경에서 주입하고 모든 서버 인스턴스가 같은 키를 사용해야 해요. 키를 바꾸면 기존 토큰을 검증할 수 없어요.
이 명령은 JWT/CORS만 설정하며 DB 실행 환경은 위의 공통 local/prod 설정을 따라요.
테스트 프로필에만 테스트 전용 키가 있으며 기본 `./gradlew clean build`는 실제 JWT 비밀키나 MySQL 환경 변수를 요구하지 않아요.

#### 팀원용 로그인 회원 식별

컨트롤러에서 공통 인증 객체를 받아 `member.memberId()`를 사용해요.

```java
public ResponseEntity<ApiResponse<Long>> example(@AuthenticationPrincipal AuthenticatedMember member) {
    return ApiResponse.success(SuccessCode.OK, member.memberId());
}
```

`AuthenticatedMember`는 `org.example.facenack.global.security`, `AuthenticationPrincipal`은 `org.springframework.security.core.annotation` 패키지예요.
게시글·댓글·과자 GET 조회와 Swagger, 회원가입·중복 확인·로그인은 공개하며 나머지 경로는 인증을 요구해요.
공개 게시글 조회도 유효한 Bearer JWT가 있으면 같은 인증 객체를 받을 수 있어요. 비로그인 요청에서는 `member`가 null이므로 분기하세요.
공개 API라도 잘못된 JWT를 보내면 `COMMON401`을 반환해요. 게시글·댓글 작성자 여부 등의 객체별 권한 검증은 각 담당 서비스에서 별도로 수행해야 해요.
