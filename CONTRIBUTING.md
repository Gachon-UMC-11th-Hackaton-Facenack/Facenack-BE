# 🤝 Contributing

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
