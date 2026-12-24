# API 사용 이력 검증 결과

[사례 README로 돌아가기](../README.md)

**요청 1회 DB 적재 5행 → 1행. 워커 저장 대기 중 HTTP 200·DB 0행, 해제 후 DB 1행.**

2026-12-24에 Windows, JDK 21, Gradle 8.5, Spring Boot 3.3.0에서 가상 카탈로그 예제를 검증했습니다. MockMvc에서 호출하고 인메모리 H2의 실제 저장 행을 확인했습니다.

| 확인 항목 | 시험 방법 | 확인한 결과 |
| --- | --- | --- |
| [기준 프로필의 중복 적재](../src/test/java/com/example/auditlog/SynchronousAuditTest.java) | `baseline`에서 `GET /api/catalog` 1회 호출 후 DB 조회 | 내부 조회 3행·Service 1행·Controller 1행 |
| [개선 프로필의 Controller 적재](../src/test/java/com/example/auditlog/ControllerAuditTest.java) | 같은 API를 호출하고 작업 제출과 DB 행을 확인 | 제출 1건·Controller 이력 1행 |
| [공통 조회 제외](../src/test/java/com/example/auditlog/ControllerAuditTest.java) | `@NoLogging`을 적용한 `GET /api/catalog/options` 호출 | HTTP 200·제출 0건 |
| [비동기 저장의 응답 경계](../src/test/java/com/example/auditlog/AsyncWriteBoundaryTest.java) | 래치로 워커를 쓰기 직전에 대기시키고 응답을 확인한 뒤 해제 | 대기 중 HTTP 200·DB 0행, 해제 후 DB 1행. 워커 이름은 `AuditLog-`로 시작 |

**테스트 4건 통과, 실패·건너뜀 0건.** 실행용 JAR 빌드도 통과했습니다. [로컬 테스트 실행](../README.md#테스트로-재현)

업무 당시의 5행 → 1행은 직무 목록 API의 호출 기록에서 관측했습니다. 이 문서의 표는 공개 예제에서 독립적으로 재현한 적재 건수와 응답 순서입니다.
