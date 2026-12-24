# Engineering Portfolio

백엔드 개발과 서비스 운영에서 만난 문제를 정리합니다. 실무 사례는 가상 데이터로 재구현하고, 기술 실험에서는 조건을 바꿔 가며 결과를 비교합니다.

> 각 주제의 질문과 검증 계획을 정리했습니다. API 이력 중복 제거와 비동기 저장 사례의 [예제 코드](./case-studies/async-audit-log/)와 [검증 결과](./case-studies/async-audit-log/docs/verification.md)를 볼 수 있습니다.

## 대표 프로젝트

| 프로젝트 | 검증할 질문 |
| --- | --- |
| [교육기관 수료증 일괄 발급](https://github.com/LeticiaKang/case-course-certificates) | 동시 신청과 메시지 발행 실패가 겹쳐도 한도를 한 번만 차감할 수 있을까? |
| [백엔드 부하 테스트와 병목 분석](https://github.com/LeticiaKang/lab-performance-testing) | HikariCP 대기가 늘었을 때 풀 크기와 SQL 지연의 영향을 어떻게 구분할까? |

## [실무 사례 재구현](./case-studies/)

| 주제 | 핵심 질문 |
| --- | --- |
| [교과과정 통계 조회 개선](./case-studies/sql-query-optimization/) | 두 학기의 통계를 한 번에 조회해도 결과가 같을까? |
| [엑셀 일괄 등록과 롤백](./case-studies/excel-transaction/) | 파일 중간에 오류가 나면 앞서 저장한 행은 어떻게 될까? |
| [API 이력 중복 제거와 비동기 저장](./case-studies/async-audit-log/) | 요청 한 건에 여러 로그가 쌓이는 원인은 무엇일까? |
| [소셜 계정 복구](./case-studies/social-account-recovery/) | 전화번호가 바뀌거나 다른 사람에게 재할당되면 어떤 계정을 복구해야 할까? |

## [기술 실험](./labs/)

| 주제 | 핵심 질문 |
| --- | --- |
| [Redis 요청 수 제한](./labs/redis-rate-limit/) | 동시 요청에서도 허용 건수와 만료 시간을 지킬 수 있을까? |
| [HTTP 재시도 정책](./labs/http-retry-policy/) | 서버가 요청을 처리한 뒤 응답만 유실되면 재시도해도 될까? |
| [Spring 트랜잭션 전파](./labs/transaction-propagation/) | 외부 트랜잭션이 롤백되면 내부 작업도 취소될까? |
| [정적 리소스 압축](./labs/response-compression/) | 같은 파일을 압축하면 실제 전송량은 얼마나 달라질까? |

## [운영과 장애 분석](./notes/)

| 주제 | 핵심 질문 |
| --- | --- |
| [인증서 발급과 내부 DNS](./notes/hairpin-nat/) | 같은 주소가 외부에서는 열리는데 내부 검증은 왜 시간 초과될까? |
| [네트워크 지연 분석](./notes/network-latency/) | 응답 지연이 커졌을 때 어느 구간부터 확인할까? |
| [DinD에서 Kaniko로 전환](./notes/dind-to-kaniko/) | Docker 버전이 같아도 이미지 푸시 결과가 달라지는 이유는 무엇일까? |
| [서버 이관과 복원 검증](./notes/server-migration/) | DNS 전환 전에 복원 상태를 어떻게 확인할까? |
