# 계산기 프로젝트 작업 원칙

- 로컬 웹 페이지 계산기. Spring Boot 4.2(Java 21, Gradle Kotlin DSL, `gradlew.bat`) + 정적 HTML/JS. 상세는 `docs/DESIGN.md`.
- **TDD 필수** (상세·테스트 목록은 `docs/TDD.md`): 실패하는 테스트를 먼저 작성(Red) → 최소 구현(Green) → 리팩터링. 테스트 없이 프로덕션 코드를 추가하지 않는다.
- **설계 문서 동기화**: 기능이 추가·변경되면 같은 변경에서 `docs/DESIGN.md`(기능 목록, API 등)와 `docs/TDD.md`(테스트 목록·상태)의 해당 절과 각 "변경 이력"을 갱신한다.
- 계산 로직은 `engine` 패키지(Spring 비의존)에 두고, 금액·소수는 `BigDecimal`만 사용한다.
