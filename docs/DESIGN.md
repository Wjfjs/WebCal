# 계산기 웹 애플리케이션 설계 문서

> 최종 수정: 2026-12-17 · 상태: v1.0 (완료)
> 원칙: **TDD**로 개발하고, 기능이 추가·변경되면 이 문서를 같은 변경에서 함께 갱신한다.

## 1. 목표와 범위

로컬에서 실행하는 계산기 웹 페이지. 브라우저에서 `http://localhost:8080` 으로 접속해 사용한다.

### 1.1 MVP 기능 (v0.1)
| ID | 기능 | 설명 |
|----|------|------|
| F-01 | 사칙연산 | `+ - * /` |
| F-02 | 나머지 | `%` (modulo) |
| F-03 | 괄호 | 중첩 괄호, 연산자 우선순위 |
| F-04 | 단항 음수 | `-5`, `3*-2`, `-(1+2)` |
| F-05 | 소수 | `0.1+0.2 = 0.3` (BigDecimal, 부동소수 오차 없음) |
| F-06 | 오류 처리 | 0으로 나누기, 문법 오류, 빈 입력, 너무 긴 입력 |
| F-07 | 계산 기록 | 최근 계산 목록 조회/전체 삭제 (메모리 보관, 서버 재시작 시 초기화) |
| F-08 | 키보드 입력 | 숫자/연산자/Enter(=)/Backspace/Esc(C) |

### 1.2 범위 밖 (추후 후보)
공학용 함수(sin, log, 거듭제곱), 기록 영구 저장(DB), 다국어, 사용자 계정.

## 2. 기술 스택 (추천)

| 영역 | 선택 | 이유 |
|------|------|------|
| 언어/런타임 | Java 21 (LTS) | 요청한 Spring Boot 생태계, BigDecimal 내장 |
| 프레임워크 | Spring Boot 4.2 (spring-boot-starter-webmvc) | 정적 리소스 + REST를 한 프로세스로 제공 |
| 빌드 | Gradle (Kotlin DSL) | |
| 프론트엔드 | 정적 HTML + CSS + 바닐라 JS | 빌드 도구 불필요, 로컬 실행에 충분. 로직은 서버가 담당 |
| 테스트 | JUnit 5, AssertJ, MockMvc(`@WebMvcTest`/`@SpringBootTest`) | |
| E2E | Playwright for Java (설치된 Microsoft Edge 사용, 브라우저 다운로드 없음) | `e2eTest` 태스크로 분리 |

계산 로직을 서버에 두는 이유: 테스트하기 쉽고(순수 Java 단위 테스트), 정밀도·오류 규칙을 한 곳에서 관리할 수 있다.

## 3. 아키텍처

```
Browser (index.html + app.js)
   │  POST /api/calculate {"expression":"1+2*3"}
   ▼
CalculatorController  ──►  CalculatorService ──► ExpressionParser (재귀 하강 파서)
   │                           │
   │                           └──► HistoryStore (인메모리, 최대 50건)
   ▼
JSON 응답 {"result":"7"} 또는 오류 {"code":"DIVISION_BY_ZERO","message":"..."}
```

### 3.1 패키지 구조
```
com.webcal
 ├─ CalculatorApplication
 ├─ web        CalculatorController, HistoryController, ApiExceptionHandler, dto(Request/Response/ErrorResponse)
 ├─ service    CalculatorService, HistoryStore
 └─ engine     ExpressionParser, CalculationException, ErrorCode (Spring 의존성 없음, 순수 Java)
```
`engine` 패키지는 프레임워크에 의존하지 않아 가장 빠른 단위 테스트의 대상이 된다.

### 3.2 계산 엔진 규칙
- 문법 (우선순위 낮음 → 높음):
  ```
  expr   := term   (('+' | '-') term)*
  term   := unary  (('*' | '/' | '%') unary)*
  unary  := '-' unary | '+' unary | primary
  primary:= NUMBER | '(' expr ')'
  ```
- 숫자는 `BigDecimal`. 나눗셈은 `MathContext(20)` 로 반올림, 결과 표시 시 `stripTrailingZeros().toPlainString()`.
- 허용 문자: 숫자, `.`, `+ - * / %`, `( )`, 공백. 그 외는 `INVALID_CHARACTER`.
- 표현식 최대 길이 200자, 괄호 중첩 깊이 최대 50 (초과 시 `SYNTAX_ERROR`). 공백은 무시한다.
- 검사 순서: 빈 입력 → 길이 → 허용 문자 → 문법/계산. 따라서 `1+a`는 `INVALID_CHARACTER`.
- `ExpressionParser`는 호출 간 상태를 가지므로 **스레드 간 공유 금지**. 서비스에서는 요청마다 새 인스턴스를 만든다.
- 결과는 `BigDecimal`(`stripTrailingZeros`) 로 반환하고, 문자열화는 `toPlainString()` 으로 한다. 오류는 `CalculationException(ErrorCode)`.
- `x % 0`, `x / 0` → `DIVISION_BY_ZERO`.

## 4. API 명세

### 4.1 `POST /api/calculate`
요청
```json
{ "expression": "(1+2)*3" }
```
성공 `200`
```json
{ "expression": "(1+2)*3", "result": "9" }
```
오류 `400`
```json
{ "code": "DIVISION_BY_ZERO", "message": "0으로 나눌 수 없습니다." }
```

| code | 상황 |
|------|------|
| `EMPTY_EXPRESSION` | 빈 문자열/공백 |
| `INVALID_CHARACTER` | 허용되지 않은 문자 |
| `SYNTAX_ERROR` | 괄호 불일치, 연산자 연속 등 |
| `DIVISION_BY_ZERO` | 0으로 나누기/나머지 |
| `EXPRESSION_TOO_LONG` | 200자 초과 |
| `INVALID_REQUEST` | 요청 본문이 JSON이 아니거나 읽을 수 없음 (`expression` 필드 누락은 `EMPTY_EXPRESSION`) |

### 4.2 `GET /api/history`
`200` → `[{"expression":"1+1","result":"2"}, ...]` (최신순, 최대 50건). 성공한 계산만 기록한다.

### 4.3 `DELETE /api/history`
`204` No Content. 기록 전체 삭제.

## 5. UI 설계

- 단일 페이지: 표시창(입력 중인 식 + 결과), 버튼 그리드(0–9, `.`, `+ − × ÷ %`, `( )`, `C`, `⌫`, `=`), 우측/하단 기록 패널.
- `=` 클릭 시 `/api/calculate` 호출 → 결과를 표시창에 반영, 오류는 표시창 하단에 메시지.
- 버튼의 `×`, `÷` 는 전송 전 `*`, `/` 로 변환.
- 기록 항목 클릭 시 해당 식을 입력창에 불러온다.
- 키보드 매핑: 숫자/연산자 그대로(`x`는 `*`), `Enter`·`=`=`=`, `Backspace`=⌫, `Esc`=C.
- 계산 직후 결과는 입력창에 남고 윗줄에 `이전 식 =` 이 표시된다. 이어서 연산자를 누르면 결과로 계속 계산하고, 숫자·괄호를 누르면 새 식을 시작한다.
- "=" 응답을 기다리는 사이 식이 바뀌었으면 늦게 온 결과는 버린다.
- 파일: `src/main/resources/static/{index.html, style.css, app.js}` (빌드 도구 없음). 서버 오류 메시지(`message`)를 그대로 표시한다.

## 6. 테스트 전략 (TDD)

개발은 TDD(Red → Green → Refactor)로 진행한다. 테스트 계층, 규칙, 테스트 목록, 완료 기준은 별도 문서 **[TDD.md](TDD.md)** 에서 관리한다.

## 7. 구현 단계

| 단계 | 내용 | 완료 기준 |
|------|------|-----------|
| 0 ✅ | Gradle + Spring Boot 프로젝트 골격 | `./gradlew test` 통과(빈 컨텍스트) — 완료 |
| 1 ✅ | `engine` TDD (TDD.md 4.1) | 단위 테스트 전부 통과 — 완료 |
| 2 ✅ | `service` + `web` API TDD (TDD.md 4.2) | MockMvc 테스트 통과 — 완료 |
| 3 ✅ | 정적 UI + 기록 패널 | 브라우저에서 수동 확인 — 완료 |
| 4 ✅ | Playwright E2E | 주요 흐름 자동화 — 완료 |

## 8. 실행 방법 (구현 후 갱신)
```
.\gradlew.bat bootRun   # http://localhost:8080 (Windows; 그 외 ./gradlew)
# 8080이 사용 중이면: .\gradlew.bat bootRun --args=--server.port=8081
.\gradlew.bat test      # 빠른 테스트 (E2E 제외)
.\gradlew.bat e2eTest   # 브라우저 E2E (Microsoft Edge 필요)
```

## 9. 보류 사항
- [ ] (보류) 기록을 재시작 후에도 유지할지 (유지 시 H2 파일 DB 또는 JSON 파일). 현재는 메모리 보관, 재시작 시 초기화. 착수 시 F-07 변경으로 취급해 TDD.md에 테스트부터 추가한다.

## 10. 변경 이력
| 날짜 | 버전 | 변경 내용 |
|------|------|-----------|
| 2026-12-17 | 0.1 | 최초 설계 작성 |
| 2026-12-17 | 0.2 | 테스트 전략(6절)을 TDD.md로 분리 |
| 2026-12-17 | 1.0 | 프로젝트 완료(0–4단계). 기록 영구 저장 여부는 보류 사항으로 이관 |
| 2026-12-17 | 0.8 | 패키지/그룹 ID를 com.webcal로 확정(구 com.example.calculator), 미결정 항목 제거 |
| 2026-12-17 | 0.7 | 4단계 완료: Playwright(Java) E2E 도입(e2eTest 분리), UI 늦은 응답 무시 처리 추가 |
| 2026-12-17 | 0.6 | 3단계 완료: 정적 UI(index.html/style.css/app.js) 구현, UI 동작 규칙과 실행 시 포트 충돌 안내 추가 |
| 2026-12-17 | 0.5 | 2단계 완료: API 구현(CalculatorController, HistoryController, ApiExceptionHandler), HistoryStore(스레드 안전, 최대 50건), 오류 코드 INVALID_REQUEST 추가 |
| 2026-12-17 | 0.4 | 1단계 완료. 별도 Tokenizer 없이 파서가 문자열을 직접 스캔하도록 구조 단순화, 오류·검사 순서 규칙 명시 |
| 2026-12-17 | 0.3 | 0단계 완료. Spring Boot 3.x → 4.2.0(현행 최신), Gradle 9.9.4 wrapper 사용 |
