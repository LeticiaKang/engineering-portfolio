# API 이력 중복 제거와 비동기 저장

중첩 메서드마다 기록하던 API 이력을 Controller에서 한 번만 남기고, DB 저장을 별도 워커로 분리했습니다.

[검증 결과 보기](docs/verification.md) · [핵심 코드 3개](#핵심-코드-3개) · [테스트로 재현](#테스트로-재현) · [실무 사례 목록](../)

| 근거 | 확인한 결과 |
| --- | --- |
| 실무 관측 | 직무 목록 API 1회 비교에서 사용 이력 **5행 → 1행** |
| 공개 재구현 | 가상 카탈로그 API 1회 호출에서 H2 적재 **5행 → 1행** |
| 공개 재구현 | 워커가 저장을 기다리는 동안 **HTTP 200·DB 0행**, 대기 해제 후 **DB 1행** |

업무에서 AOP 적용 범위 변경과 Spring `@Async` 기반 로그 적재를 직접 구현했습니다. 공개 예제는 그 처리 흐름을 가상 카탈로그와 인메모리 H2에 옮겨 재현합니다.

## 핵심 코드 3개

| 읽는 순서 | 확인할 동작 |
| --- | --- |
| 1. [ControllerAuditAspect](src/main/java/com/example/auditlog/logging/ControllerAuditAspect.java) | Controller에만 AOP를 적용하고 `@NoLogging`이 붙은 호출을 제외합니다. |
| 2. [AsyncAuditWriter](src/main/java/com/example/auditlog/logging/AsyncAuditWriter.java) | `@Async("logExecutor")`로 저장 작업을 실행합니다. [AuditStore](src/main/java/com/example/auditlog/logging/AuditStore.java)가 워커 스레드에서 트랜잭션을 열고 저장합니다. |
| 3. [AsyncWriteBoundaryTest](src/test/java/com/example/auditlog/AsyncWriteBoundaryTest.java) | 워커를 DB 쓰기 직전에 대기시키고, 요청이 끝난 시점과 워커를 풀어 준 뒤의 DB 행 수를 각각 확인합니다. |

[변경 전 AOP](src/main/java/com/example/auditlog/logging/SynchronousAuditAspect.java) · [요청 값 추출](src/main/java/com/example/auditlog/logging/AuditInvocation.java) · [스레드풀 설정](src/main/java/com/example/auditlog/logging/AuditExecutorConfiguration.java)

## 두 변경이 해결한 문제

1. **기록 범위를 Controller로 줄였습니다.** 기존에는 Controller 1개, Service 1개, 내부 조회 3개의 정상 반환마다 이력을 동기 저장했습니다. 범위를 좁힌 뒤에는 한 요청에 한 건을 남깁니다.
2. **DB 저장을 워커로 분리했습니다.** 요청 스레드는 메서드·경로·시각 등 필요한 값으로 이력 객체를 만들어 작업을 제출합니다. 별도 워커가 DB에 쓰므로 제출이 성공한 요청은 저장이 끝나기 전에 결과를 반환할 수 있습니다.

```mermaid
flowchart LR
    subgraph CALLER["요청 스레드"]
        A["Controller → Service → 조회"] --> B["ControllerAuditAspect<br/>이력 생성·작업 제출"]
        B --> C["HTTP 결과 반환"]
    end
    subgraph WORKER["로그 워커"]
        D["AsyncAuditWriter"] --> E["AuditStore<br/>저장 트랜잭션"] --> F[("H2 audit_log")]
    end
    B --> D
```

실행기는 기본 스레드 5개, 최대 10개, 대기 큐 500개를 사용합니다. 스레드와 큐가 모두 차면 제출이 거부될 수 있고, 워커에서 DB 쓰기에 실패하면 오류를 기록합니다. 이 예제는 메모리 큐를 사용하므로 사용 이력을 반드시 보존해야 하는 환경에서는 별도의 저장·재처리 정책이 필요합니다.

## 테스트로 재현

JDK 21을 준비하고 [저장소 ZIP](https://github.com/LeticiaKang/engineering-portfolio/archive/refs/heads/main.zip)을 풀어 아래 명령을 루트에서 실행합니다. 첫 실행에서는 Gradle Wrapper가 Gradle 8.5와 의존성을 내려받습니다.

**Windows PowerShell**

```powershell
cd case-studies/async-audit-log
.\gradlew.bat test
```

**macOS · Linux**

```sh
cd case-studies/async-audit-log
./gradlew test
```

기대 결과는 **4건 통과**입니다. 터미널에 각 테스트의 `PASSED`가 보이고, 상세 리포트는 사례 디렉터리의 `build/reports/tests/test/index.html`에 생성됩니다. 각 테스트가 무엇을 확인하는지는 [검증 결과](docs/verification.md)에서 볼 수 있습니다.

<details>
<summary>로컬에서 API 응답도 확인하기</summary>

사례 디렉터리에서 Windows는 `.\gradlew.bat bootRun`, macOS·Linux는 `./gradlew bootRun`을 실행합니다. 서버가 뜨면 다른 터미널이나 브라우저에서 `GET http://127.0.0.1:8080/api/catalog`를 호출합니다. 응답의 `count`는 2입니다. 두 프로필의 DB 적재 행 수는 위 자동화 테스트로 비교합니다.

</details>
