# WebCal

**TDD와 E2E 테스트 방식을 직접 적용해 보며 공부하는 학습용 프로젝트**입니다.
로컬에서 실행하는 웹 계산기(Spring Boot + 정적 HTML/JS)를 **설계 문서 → 테스트 먼저 → 구현** 순서로 만들었고, 그 과정을 문서와 커밋으로 남겼습니다.

## 📚 문서

| | 문서 | 내용 |
|---|------|------|
| ⭐ | [설계 문서 (DESIGN.md)](docs/DESIGN.md) | 기능 목록, 아키텍처, API 명세, 계산 엔진 규칙, 구현 단계, 변경 이력 |
| ⭐ | [TDD 문서 (TDD.md)](docs/TDD.md) | 테스트 전략·계층, 작성 규칙, 번호가 붙은 테스트 목록과 상태, 완료 기준 |
| | [작업 원칙 (CLAUDE.md)](CLAUDE.md) | TDD 필수, 기능이 바뀌면 두 문서를 같은 변경에서 갱신 |

⭐ 표시는 이 프로젝트를 이해하려면 먼저 읽어야 할 핵심 문서입니다.

## 🎯 이 프로젝트에서 공부한 것

- ⭐ **TDD (Red → Green → Refactor)**: 실패하는 테스트를 먼저 쓰고, 통과시키는 최소 코드만 작성했습니다.
  - 예: 0단계 `contextLoads` 테스트는 `@SpringBootConfiguration`이 없어 먼저 실패했고, `CalculatorApplication`을 추가해 통과시켰습니다.
- ⭐ **E2E 테스트**: Playwright(Java)로 실제 브라우저에서 버튼·키보드·기록 패널 흐름을 검증합니다.
  - 앱을 일부러 깨뜨렸을 때 테스트가 실제로 실패하는지 확인했고, E2E가 "응답을 기다리는 사이 입력을 고치면 늦은 결과가 덮어쓰는" UI 결함을 찾아냈습니다.
- **테스트 피라미드**: 단위(가장 많음) → 슬라이스 → 통합 → E2E(최소).
- **문서와 코드의 동기화**: 기능이 바뀌면 설계 문서·TDD 문서·변경 이력을 같은 변경에서 갱신합니다.

## ✨ 기능

사칙연산과 `%`, 괄호, 단항 음수, 소수(`BigDecimal`이라 `0.1+0.2=0.3`), 오류 처리(0으로 나누기·문법 오류 등), 계산 기록(최근 50건, 메모리), 키보드 입력.
자세한 내용은 [설계 문서](docs/DESIGN.md)를 참고하세요.

## 🧰 기술 스택

Java 21 · Spring Boot 4.2 · Gradle(Kotlin DSL) · 정적 HTML/CSS/JS · JUnit 5 · AssertJ · MockMvc · Playwright for Java

## ▶️ 실행과 테스트

```powershell
.\gradlew.bat bootRun     # http://localhost:8080
.\gradlew.bat test        # 빠른 테스트 (단위·슬라이스·통합)
.\gradlew.bat e2eTest     # 브라우저 E2E (Microsoft Edge 필요)
```

8080 포트가 사용 중이면 `.\gradlew.bat bootRun --args=--server.port=8081`로 실행하세요.
Linux/macOS에서는 `./gradlew`를 사용합니다. E2E는 PC에 설치된 Microsoft Edge를 사용합니다(브라우저 바이너리를 따로 받지 않음).

## 🗂️ 구조

```
src/main/java/com/webcal
 ├─ engine    ExpressionParser 등 계산 엔진 (Spring 비의존, 순수 Java)
 ├─ service   CalculatorService, HistoryStore
 └─ web       REST 컨트롤러, 예외 처리
src/main/resources/static   index.html, style.css, app.js
src/test/java/com/webcal    단위·슬라이스·통합 테스트, e2e/ (Playwright)
docs/                       DESIGN.md, TDD.md
```

## 📌 보류

기록을 서버 재시작 후에도 유지할지(H2 또는 파일 저장)는 보류했습니다. 현재는 메모리에만 보관합니다. 자세한 내용은 [설계 문서의 보류 사항](docs/DESIGN.md)을 참고하세요.
