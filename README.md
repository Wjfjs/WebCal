# WebCal

로컬에서 실행하는 웹 계산기입니다. 기능 자체보다 **설계 문서 → 테스트 → 구현** 순서의 개발 과정을 연습하고 기록하는 데 목적을 둔 학습 프로젝트로, TDD와 브라우저 E2E 테스트를 전 과정에 적용했습니다.

Java 21 · Spring Boot 4.2 · Gradle · JUnit 5 · Playwright

## 개요

- 브라우저에서 `http://localhost:8080` 으로 접속해 사용하는 계산기
- 계산 로직은 서버(Spring Boot)가 담당하고, 화면은 빌드 도구 없는 정적 HTML/CSS/JS
- 사칙연산, 나머지, 괄호, 단항 음수, 소수, 계산 기록, 키보드 입력 지원
- `BigDecimal` 기반이라 `0.1 + 0.2 = 0.3` 처럼 부동소수 오차가 없음

## 문서

| 문서 | 내용 |
|------|------|
| **[DESIGN.md](docs/DESIGN.md)** (핵심) | 기능 목록, 아키텍처, API 명세, 계산 엔진 규칙, 구현 단계, 변경 이력 |
| **[TDD.md](docs/TDD.md)** (핵심) | 테스트 전략과 계층, 작성 규칙, 번호가 붙은 테스트 목록과 상태, 완료 기준 |
| [CLAUDE.md](CLAUDE.md) | 작업 원칙: TDD 필수, 기능이 바뀌면 두 문서를 같은 변경에서 갱신 |

## 개발 방식

### TDD
실패하는 테스트를 먼저 작성하고(Red), 통과시키는 최소 코드만 구현한 뒤(Green), 통과 상태에서만 정리(Refactor)했습니다. 테스트 목록은 [TDD.md](docs/TDD.md)에 번호와 상태로 관리하며, 구현은 그 순서를 따랐습니다.

| 단계 | 범위 | 테스트 계층 |
|------|------|-------------|
| 0 | 프로젝트 골격 | 컨텍스트 로드 |
| 1 | 계산 엔진 (`engine`) | 단위 (파라미터화 테스트 중심) |
| 2 | 서비스·API | 단위, `@WebMvcTest` 슬라이스, `@SpringBootTest` 통합 |
| 3 | 정적 UI | 통합 (정적 리소스 제공 확인) |
| 4 | 화면 흐름 | Playwright E2E |

### E2E
Playwright for Java로 실제 브라우저(Microsoft Edge)에서 버튼 입력, 키보드 입력, 오류 표시, 기록 패널을 검증합니다(7개 시나리오). 빠른 테스트와 분리해 `e2eTest` 태스크로 실행합니다.

### 테스트에서 배운 점
- 앱을 일부러 깨뜨려(요청 URL 변경) E2E가 실제로 실패하는지 확인한 뒤 원복해, 테스트가 통과만 하는 것이 아님을 검증했습니다.
- E2E가 UI 결함을 발견했습니다. "=" 응답을 기다리는 사이 사용자가 식을 고치면 늦게 도착한 결과가 입력을 덮어쓰는 문제였고, 오래된 응답을 버리도록 고쳤습니다.
- 처음부터 통과한 테스트는 새 동작을 검증하는 것이 아니라 통합 확인용이라는 점을 문서에 구분해 기록했습니다.

## 설계 요약

```
Browser (index.html + app.js)
   │  POST /api/calculate
   ▼
CalculatorController ─► CalculatorService ─► ExpressionParser (engine)
                              └────────────► HistoryStore (인메모리, 최대 50건)
```

- `engine` 패키지는 Spring에 의존하지 않는 순수 Java로, 가장 빠른 단위 테스트의 대상입니다.
- 오류는 `CalculationException(ErrorCode)`로 표현하고, API에서 `400 {code, message}`로 변환합니다.
- 엔진 규칙(연산자 우선순위, 길이·중첩 제한, 검사 순서)은 [DESIGN.md](docs/DESIGN.md)에 정리되어 있습니다.

### API

| 메서드 | 경로 | 설명 |
|--------|------|------|
| POST | `/api/calculate` | 식을 계산하고 성공 시 기록에 추가 |
| GET | `/api/history` | 계산 기록 조회 (최신순) |
| DELETE | `/api/history` | 계산 기록 삭제 |

## 실행

```powershell
.\gradlew.bat bootRun     # http://localhost:8080
.\gradlew.bat test        # 단위 · 슬라이스 · 통합 테스트
.\gradlew.bat e2eTest     # 브라우저 E2E (Microsoft Edge 필요)
```

8080 포트가 사용 중이면 `.\gradlew.bat bootRun --args=--server.port=8081` 로 실행합니다. Linux/macOS에서는 `./gradlew` 를 사용합니다.

## 프로젝트 구조

```
src/main/java/com/webcal
 ├─ engine     계산 엔진 (ExpressionParser, ErrorCode, CalculationException)
 ├─ service    CalculatorService, HistoryStore
 └─ web        REST 컨트롤러, 예외 처리
src/main/resources/static    index.html, style.css, app.js
src/test/java/com/webcal     단위 · 슬라이스 · 통합 테스트, e2e/ (Playwright)
docs/                        DESIGN.md, TDD.md
```

## 보류 사항

기록의 영구 저장(H2 또는 파일)은 보류했습니다. 현재는 메모리에만 보관하며 서버를 재시작하면 초기화됩니다. 착수하면 기능 변경으로 보고 [TDD.md](docs/TDD.md)에 테스트부터 추가합니다.
