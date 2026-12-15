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
|  회원 | 회원가입, 로그인, 아이디 중복 확인 |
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


### 공통 응답 형식

모든 API는 아래 형식으로 응답합니다.

```json
{
  "isSuccess": true,
  "code": "COMMON200",
  "message": "요청에 성공했습니다.",
  "data": { }
}
```

- 비즈니스 예외는 `throw new CustomException(ErrorCode.POST_NOT_FOUND)`처럼 던지면 `GlobalExceptionHandler`가 위 형식으로 바꿔서 응답합니다.
- 새 에러는 `ErrorCode` enum에 `{도메인}{HTTP상태}` 형식의 코드로 추가합니다. (예: `POST404`,`POST404_2`)

<br>

## 🤝 협업 규칙

### Branch 전략

```
main      ← 배포 브랜치 (직접 push 금지)
 └ develop    ← 개발 통합 브랜치
    └ feat/#이슈번호-기능명    ← 기능 개발 브랜치
```

- 작업 전에 **이슈를 먼저 만들고**, 이슈 번호로 브랜치를 만들어요.
- 브랜치 이름 예시: `feat/#3-post-create`, `fix/#12-like-count`
- 작업이 끝나면 `develop`으로 PR을 올리고, 머지한 브랜치는 삭제해요.

### Commit Convention

```
타입: 작업 내용 요약
```

| 타입 | 설명 |
| --- | --- |
| `feat` | 새로운 기능 추가 |
| `fix` | 버그 수정 |
| `refactor` | 기능 변화 없는 코드 개선 |
| `chore` | 빌드, 설정, 패키지 등 기타 작업 |
| `docs` | 문서 수정 (README 등) |
| `test` | 테스트 코드 추가/수정 |
| `style` | 포맷팅, 세미콜론 등 로직과 무관한 변경 |

예시: `feat: 게시글 좋아요순 정렬 구현`

### PR 규칙

- PR 제목은 커밋 컨벤션과 같은 형식으로 써요.
- 본문에는 **작업 내용, 관련 이슈(`close #번호`), 테스트 방법**을 적어요.
- **팀원 1명 이상 Approve** 후 머지해요.
- 머지 전에 로컬에서 `./gradlew build`가 통과하는지 확인해요.

### Code Convention

- 클래스는 `PascalCase`, 메서드와 변수는 `camelCase`, 상수는 `UPPER_SNAKE_CASE`로 써요.
- DTO 이름은 `{기능}{Request|Response}`로 써요. (예: `PostCreateRequest`)
- 엔티티는 `BaseEntity`를 상속하고, `@Setter`는 쓰지 않아요.
- 컨트롤러는 항상 `ApiResponse`로 감싸서 응답해요.
- DB 스키마를 바꿀 때는 이미 적용된 마이그레이션 파일을 고치지 않고, 새 버전 파일(`V2__설명.sql`)을 추가해요.

<br>

## 🚀 실행 방법

```bash
git clone https://github.com/Gachon-UMC-11th-Hackaton-Facenack/Facenack-BE.git
cd Facenack-BE
./gradlew bootRun
```

> DB 접속 정보 등 환경 변수는 팀 채널에서 공유해요. 비밀 값은 절대 커밋하지 않아요.
