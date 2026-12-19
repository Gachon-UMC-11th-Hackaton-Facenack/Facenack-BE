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
| AI | Google Gemini (`gemini-3.1-flash-lite` 분석, `gemini-nano-banana-3` 생성) |
| Infra | AWS EC2 · RDS MySQL 8.4 · S3, Docker Compose, Caddy (HTTPS) |
| CI/CD | GitHub Actions |
| Docs | Swagger (springdoc) — `/swagger-ui.html` |

<br>

## 🏗 아키텍처

![Facenack 아키텍처](docs/images/architecture.png)

<br>

## 🗂 프로젝트 구조

도메인별로 패키지를 나누고, 여러 도메인이 함께 쓰는 코드는 `global`에 둬요.

```
src/main/java/org/example/facenack
├── domain
│   ├── auth          # 로그인 (JWT)
│   ├── member        # 회원
│   ├── snack         # 과자 · 과자 도감
│   ├── generation    # 얼굴 분석 + 이미지 생성
│   ├── post          # 게시글
│   ├── comment       # 댓글
│   ├── like          # 좋아요
│   └── report        # 신고
│       ├── controller
│       │   └── docs  # Swagger 명세 인터페이스
│       ├── service
│       ├── repository
│       ├── entity
│       └── dto
└── global
    ├── ai            # GeminiClient (얼굴 분석 · 이미지 생성)
    ├── security      # JWT 필터, SecurityConfig
    ├── storage       # 이미지 저장소 (S3 / 로컬)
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

