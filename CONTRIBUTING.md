# Contributing

> ⚠️ **초안(Draft)**: 이 문서는 아직 확정되지 않았으며 규칙이 수정·추가될 수 있습니다.

## 브랜치 & PR

- `feat/PK-<티켓번호>-<설명>` 브랜치에서 작업 → `develop`으로 PR
- 릴리즈: `develop` → `main` (버전업 커밋: `chore: x.y.z로 버전업`)
- PR 제목에 JIRA 티켓 번호를 포함하고 [PR 템플릿](.github/pull_request_template.md)을 따른다.
- PR 전에 `./gradlew build`가 통과하는지 확인한다.

## 커밋 메시지

한국어 + Conventional Commits 접두사 (`feat:`, `fix:`, `refactor:`, `test:`, `docs:`, `chore:`, `chore(deps):`)

```
feat: 핑퐁 답변 작성 기능 추가
```

## 용어

기획 문서와 코드에서 이름이 다른 것은 아래처럼 대응한다. 새 코드는 코드 이름을 쓴다.

| 기획 용어 | 코드 이름 | 뜻 |
|:--|:--|:--|
| 키워드 | `Keyword` | 키워드 자체 (예: 바다) |
| 게시물 | `UserKeyword` | 사용자가 키워드를 고르고 설명을 붙인 글 |
| 관리자 | `Admin` | 서비스 관리 권한을 가진 사용자 (운영자라고 쓰지 않는다) |

## 코드 규칙

1. Value Object / 도메인 모델로의 매핑은 **application** 계층에서 한다. (Primitive → Value Object, 입력 DTO → 도메인 모델)
2. DB 스키마 변경은 Flyway 마이그레이션(`src/main/resources/db/migration/V{n}__*.sql`)으로만 한다.
3. API 문서의 에러 상태 코드마다 **발생 상황, 에러 코드, UI 메시지**(`- UI 메시지: "..."`)를 적는다. (예시: `PingPongRoute.kt`의 `createPingPongAnswerDocs()`)
4. 운영 서버 사양이 작으므로 쿼리 수를 최소화하고, 인덱스와 페이지네이션을 고려한다.

## 로그 규칙

로그는 `AppLoggerFactory.createLogger<T>()`로 만든 `AppLogger`로 남긴다.

**직접 남기지 않아도 되는 것**: 모든 요청은 `CallLogging`이, 예외는 `ExceptionHandler`가 이미 기록한다. 같은 내용을 다시 남기지 않는다.

**직접 남기는 경우**

- 응답과 별개로 실패하는 작업: 알림 전송, 파일 삭제, 배치 등. 실패해도 요청은 성공하므로 로그가 없으면 실패를 알 수 없다.
- 응답은 같지만 서버에서는 경우를 구분해야 할 때: 예외의 `message`에 로그용 설명을 넣는다. 응답은 `errorCode.description`을 쓰므로 노출되지 않는다. (예: 생각 삭제 권한 없음)
- 보안 이벤트: 인증 성공·실패, 권한 거부, 관리자 접근, 개인정보 처리(가입·탈퇴·파기 등).

**수준**

| 수준 | 기준 | 예 |
|:--|:--|:--|
| `error` | 서버 문제라 조치가 필요함 | 500, 배치 실패 |
| `warn` | 요청자 원인의 실패, 정상 앱에서 나올 수 없는 요청, 요청은 성공했지만 부수 작업 실패 | 4xx 예외, 권한 거부, 알림 전송 실패 |
| `info` | 나중에 추적해야 하는 정상 사건 | 로그인 성공, 배치 시작·완료 |
| `debug` | 개발 중 확인용 | |

피드·목록처럼 자주 호출되는 정상 경로에는 `info` 이상을 남기지 않는다. 로그도 서버 자원을 쓴다.

**내용**

- 누가, 무엇을, 결과를 ID로 남긴다. 형식: `설명 | key=value, key=value`
  - 예: `"삭제 권한 없음 | requesterId=1, thoughtId=10"`
- 추적이 필요한 사건은 `LogTag.ACTION`(`LogAction`)을 붙인다.
- 개인정보 처리 기록은 `LogTag.LOG_TYPE`에 `LogType.PRIVACY`를 붙인다. 별도 파일로 분리된다.

**남기지 않는 것**

- 액세스·리프레시 토큰, FCM 토큰, 소셜 로그인 인증 값
- 설정·비밀 값: DB 연결 정보, 키, `.env`·`application-*.conf`의 값
- 사용자가 쓴 본문: 게시물, 생각, 신고 사유, 닉네임 등
- 이메일 등 개인정보. 꼭 필요하면 `masking()`으로 가린다. 내부 ID(`userId` 등)는 그대로 남겨도 된다.

**사용자 입력을 메시지에 넣을 때**: 줄바꿈으로 가짜 로그 줄을 만들 수 있으므로 `LogSanitizer.sanitize()`를 거친다. 길이가 제한 없는 값은 넣지 않는다.

> 참고: [OWASP Logging Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Logging_Cheat_Sheet.html)의 "Which events to log", "Data to exclude", "Event collection"을 이 프로젝트에 맞게 줄였다.

## 테스트 규칙

- **JUnit 4만** 사용한다. JUnit 5 어노테이션은 컴파일되지만 실행되지 않는다.
- 테스트 이름은 한국어 백틱 문장으로 쓰고, `// given` · `// when` · `// then` 구조를 따른다.
- 엔드포인트 테스트는 `TestEndpoint` 도구를 사용한다.
- 새 테이블은 `TestDatabaseFactory.kt`와 `PostgresRule.kt` 양쪽에 등록한다.

자세한 테스트 컨벤션은 [CLAUDE.md](CLAUDE.md#testing)를 참고한다.
