# API 이력 중복 제거와 비동기 저장

[전체 목차](../../) / [실무 사례 재구현](../)

**실무 경험 기반 재구현** · Java 21 · Spring Boot · Spring AOP · H2

업무 시스템에서 API 사용 이력이 중첩된 메서드마다 저장되는 원인을 분석하고 AOP 범위를 줄였습니다. Spring `@Async`와 전용 스레드풀을 사용해 로그의 DB 저장을 요청 처리 흐름에서 분리하는 기능도 직접 구현했습니다. 당시 직무 목록 API를 한 번 호출한 비교 기록에서 적재 행이 **5건에서 1건**으로 감소했습니다. 이 예제는 가상 카탈로그와 인메모리 DB로 같은 문제와 해결 방식을 재현합니다.

## 요청 한 건에 여러 로그가 쌓이는 원인은 무엇일까?

기존에는 Controller, Service, 내부 조회 메서드가 반환될 때마다 AOP가 동기적으로 이력을 저장했습니다. API 요청 한 건을 추적하는 데 필요한 이력은 Controller에서 한 번만 기록하고, 요청이 가진 메서드와 경로 등 저장에 필요한 값은 불변 객체로 만들어 워커에 전달합니다.

| 구간 | 기준 프로필 `baseline` | 개선 프로필 (기본) |
| --- | --- | --- |
| AOP 범위 | 가상 카탈로그의 Controller, Service, 데이터 메서드 | Controller 메서드. `@NoLogging` 적용 대상 제외 |
| DB 기록 | 각 메서드 반환 시 요청 스레드에서 저장 | Controller 실행 후 작업을 제출하고 워커에서 저장 |
| `GET /api/catalog` 1회 | Controller 1건 + Service 1건 + 내부 조회 3건 | Controller 1건 |

AOP 범위를 줄여 적재 건수를 줄이고, 비동기 실행으로 요청 스레드가 DB 저장 완료를 기다리는 구간을 없앴습니다. 워커의 저장 트랜잭션은 요청 처리와 분리됩니다. 제출이 성공하면 요청이 결과를 반환할 수 있으며 실제 전송과 DB 커밋의 완료 순서는 워커 스케줄링에 따라 달라집니다.

```mermaid
flowchart LR
    subgraph CALLER["요청 스레드"]
        A["Controller → Service → 조회"] --> B["LogAspect가 사용 이력 생성"]
        B --> C["logExecutor에 작업 제출"]
        C --> D["HTTP 결과 반환"]
    end
    subgraph WORKER["로그 워커"]
        E["AsyncAuditWriter"] --> F["AuditStore<br/>별도 트랜잭션"] --> G[("H2 audit_log")]
    end
    C --> E
```

## 구현 코드

| 볼 코드 | 확인할 내용 |
| --- | --- |
| [개선 전 AOP](src/main/java/io/github/leticiakang/auditlog/logging/SynchronousAuditAspect.java), [개선 후 AOP](src/main/java/io/github/leticiakang/auditlog/logging/ControllerAuditAspect.java) | 중첩 호출의 동기 저장에서 Controller 단위 기록으로 변경 |
| [NoLogging](src/main/java/io/github/leticiakang/auditlog/logging/NoLogging.java), [공통 조회 예제](src/main/java/io/github/leticiakang/auditlog/catalog/CatalogController.java) | 제외 어노테이션을 붙인 `/api/catalog/options` |
| [이력 데이터 추출](src/main/java/io/github/leticiakang/auditlog/logging/AuditInvocation.java), [Async 워커](src/main/java/io/github/leticiakang/auditlog/logging/AsyncAuditWriter.java) | 요청 스레드에서 값 추출, 별도 Spring 빈에 작업 제출 |
| [실행기](src/main/java/io/github/leticiakang/auditlog/logging/AuditExecutorConfiguration.java), [DB 저장](src/main/java/io/github/leticiakang/auditlog/logging/AuditStore.java) | core 5, max 10, 큐 500. 워커에서 호출하는 별도 저장 트랜잭션 |

## 실행 및 검증

JDK 21과 Gradle 8.5 환경에서 아래 명령을 실행합니다. 첫 실행에는 의존성을 내려받습니다.

```sh
cd case-studies/async-audit-log
gradle test
gradle bootRun
```

서버가 시작되면 `http://127.0.0.1:8080/api/catalog`로 GET 요청을 보낼 수 있습니다. 기준 프로필은 서버를 종료한 뒤 `gradle bootRun --args="--spring.profiles.active=baseline"`으로 실행합니다. 같은 요청에서 두 프로필의 DB 행 수와 응답 반환 동작은 자동화 테스트로 확인할 수 있습니다. [검증 결과와 테스트 경로](docs/verification.md)

## 운영에서 고려할 점

이 예제는 프로세스 내부의 제한된 큐에 작업을 제출합니다. 워커와 큐가 모두 포화되면 기본 정책에 따라 제출이 거부될 수 있고, 워커의 DB 저장 실패는 오류 로그에 기록됩니다. 작업을 반드시 보존해야 하는 감사 요구가 있다면 오류 이후 재처리와 저장 보장을 별도로 설계해야 합니다.
