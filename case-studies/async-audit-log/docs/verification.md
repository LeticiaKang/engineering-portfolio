# API 사용 이력 검증 결과

2026-12-24에 Windows, JDK 21, Gradle 8.5에서 Spring Boot 3.3.0 예제를 실행했습니다. MockMvc로 가상의 카탈로그 API를 호출하고 인메모리 H2에서 사용 이력 행을 확인했습니다.

| 확인 항목 | 시험 방법 | 결과 |
| --- | --- | --- |
| 기준 프로필의 중복 적재 | `baseline`에서 `GET /api/catalog` 1회 호출 후 DB 조회 | 데이터 메서드 3건, Service 1건, Controller 1건의 **총 5행**이 호출 반환 순서대로 저장됨 |
| 개선 프로필의 Controller 기록 | 기본 프로필에서 같은 API를 호출하고 작업 제출과 DB 행을 확인 | **작업 1건 제출, Controller 이력 1행 저장** |
| `@NoLogging` 적용 | `GET /api/catalog/options` 호출 후 작업 제출 건수 확인 | HTTP 200, 제출 0건 |
| 비동기 저장의 응답 경계 | 작업 데코레이터의 래치로 워커를 저장 직전에 대기시킨 뒤 요청 완료와 DB 행을 확인 | 워커 대기 중 HTTP 200·DB 0행, 래치 해제 후 DB 1행. 실행 스레드는 `AuditLog-` 접두어 사용 |

**자동화 테스트 4건 통과, 실패·건너뜀 0건.** 실행용 JAR 빌드도 통과했습니다.

```sh
cd case-studies/async-audit-log
gradle test bootJar
```

- [기준 프로필의 DB 적재 시험](../src/test/java/io/github/leticiakang/auditlog/SynchronousAuditTest.java)
- [Controller 범위와 `@NoLogging` 시험](../src/test/java/io/github/leticiakang/auditlog/ControllerAuditTest.java)
- [워커 대기 중 응답 반환 시험](../src/test/java/io/github/leticiakang/auditlog/AsyncWriteBoundaryTest.java)

업무 당시의 **5행 → 1행**은 직무 목록 API 호출 기록에서 관측한 값입니다. 위 표는 가상 카탈로그에서 동기·비동기 구조를 구현해 기록 건수와 응답 경계를 독립적으로 검증한 결과입니다.
