# ReSpark dummy-data

독립형 Java/Gradle 프로젝트입니다. ReSpark 결제 서비스 검증용 더미데이터를 SQL·CSV로 생성합니다.

실제 DB에 연결하지 않습니다. 파일만 만들고, 적재·삭제는 사용자가 별도로 수행합니다.

## 현재 구현 범위 (v1)

생성 대상:

- `payment`
- `payment_status_log`
- `payment_refund`
- 결제 단독 테스트용 논리 UUID 매핑 (`buyer` / `seller` / `product` / `trade`)

생성하지 않음:

- `payment_webhook`, `outbox_event`, `processed_event`
  - webhook 행은 원장 조회에 필요하지 않고, 실제 Stripe 이벤트 식별자와 충돌할 수 있다.
  - `PENDING`/`FAILED` outbox 행은 스케줄러가 Kafka로 발행할 수 있어 생성하지 않는다.
- 회원 / 상품 / 채팅 / 구매·배송 / 정산 테이블 생성기

## 실행 환경

- Java 17
- Gradle 9.9.2 (Wrapper 포함: `gradlew`, `gradlew.bat`)
- 의존성: Datafaker 3.0.0, JUnit 5
- Spring Boot / JPA 없음

## 빠른 실행

```bash
cd dummy-data

# 단위 테스트
./gradlew test

# SMALL 생성
./gradlew run --args="--preset small --seed 42 --dataset-id small-42"

# 사용자 지정 수량 + Seed
./gradlew run --args="--products 1000 --payments 1200 --seed 7 --dataset-id demo-01"

# SQL만
./gradlew run --args="--preset medium --format sql --dataset-id medium-01"

# 도움말
./gradlew run --args="--help"
```

성공 시에만 `output/<datasetId>/`가 생성됩니다. 이미 같은 `datasetId` 최종 디렉터리가 있으면 덮어쓰지 않고 중단합니다.

## 프리셋별 생성량

| Preset | 논리 상품(UUID) | 결제 행 수 |
| --- | ---: | ---: |
| small | 100 | 100 |
| medium | 1,000 | 1,000 |
| large | 10,000 | 10,000 |
| xl | 100,000 | 100,000 |

`weight.*`는 **거래 시나리오 가중치**입니다. 재시도 시나리오는 결제 2행을 만들므로 최종 결제 상태 비율과 가중치가 다를 수 있습니다.

## CLI 주요 옵션

| Option | 설명 |
| --- | --- |
| `--preset` | `small` / `medium` / `large` / `xl` / `custom` |
| `--products` | 논리 상품 UUID 수 (>= 1) |
| `--payments` | 생성할 `payment` 행 수 (정확 일치, >= 1) |
| `--buyers` / `--sellers` | 논리 회원 UUID 수 |
| `--seed` | 재현용 Seed (기본 42) |
| `--dataset-id` | 출력 식별자. UUID·멱등키·PG id 생성에도 포함 |
| `--format` | `sql`, `csv`, 또는 `sql,csv` |
| `--locale` | Datafaker locale (기본 `en-US`) |
| `--reference-date` | `yyyy-MM-dd` (UTC 기준일) |
| `--period-months` | 1..120 |
| `--distribution` | `uniform` / `biased` |

`dataset-id` 형식: `[A-Za-z0-9][A-Za-z0-9._-]{0,119}`

## 재현성

다음 값이 같으면 동일 식별자·동일 데이터 내용이 재생성됩니다.

- `datasetId`, `seed`, `locale`, 기준일/기간, distribution
- `products` / `payments` / `buyers` / `sellers`
- 시나리오 가중치

다른 `datasetId`는 같은 Seed여도 식별자가 겹치지 않습니다.

`manifest.properties`의 `generatedAt`은 실행 시각 메타데이터이며 데이터 재현성 대상이 아닙니다.

## 출력 구조

```text
output/<datasetId>/
  SUCCESS                 # 최종 승격 완료 표시
  manifest.properties
  summary.txt
  sql/                    # 01_payment.sql, 02_payment_status_log.sql, 03_payment_refund.sql
  csv/                    # payment.csv, payment_status_log.csv, payment_refund.csv
  mapping/                # UUID 목록
  cleanup/                # 데이터셋 전용 DELETE SQL (분할)

output/.tmp/<datasetId>-*/   # 실패 시 유지. FAILED 마커 포함 가능
```

승격은 임시 디렉터리 → 최종 디렉터리 **원자적 rename만** 사용합니다. 복사 후 덮어쓰기 fallback은 없습니다.
동일 `datasetId` 동시 실행 시에도 기존 최종 결과는 덮어쓰지 않습니다. rename 실패 시 최종 디렉터리에 부분 파일을 남기지 않고 중단하며, 임시 디렉터리 경로를 오류 메시지에 안내합니다.

## SQL / CSV 생성

- 기본: SQL + CSV 동시 생성
- `--format sql` 또는 `--format csv`로 선택 가능
- SQL은 multi-row `INSERT`, AUTO_INCREMENT `id` 및 generated `active_trade_uuid` 미포함
- `provider_session_id`를 포함하며 Checkout Session 식별자는 `cs_dummy_` 접두사를 쓴다
- CSV는 UTF-8, null은 `\N`, 필드는 quoted + `\` escape
- 상세: `docs/load-guide.md`

## DB 적재 및 정합성 검증

1. `output/<datasetId>/SUCCESS` 존재 확인
2. SQL을 `payment` → `payment_status_log` → `payment_refund` 순으로 적재
3. `validation/payment_post_load_checks.sql`로 orphan/금액/상태 점검
4. CSV 적재 시 load-guide의 `ESCAPED BY '\\'` 설정을 사용

이 프로젝트는 DB 접속·SQL 실행을 수행하지 않습니다.

## cleanup 사용 및 주의사항

- `cleanup/`의 DELETE는 해당 데이터셋 mapping UUID만 삭제합니다
- 실행 순서: refund → status_log → payment
- `TRUNCATE`, 조건 없는 `DELETE`, FK 검사 비활성화 스크립트는 제공하지 않습니다
- 적재 전에 `SUCCESS`가 없는 디렉터리는 사용하지 마세요
- 동일 `datasetId` 재생성은 최종 디렉터리를 수동 제거한 뒤에만 가능합니다

## Git 추적

`.gitignore`에서 `output/` 및 임시 파일을 제외합니다. 생성된 SQL/CSV/mapping/cleanup은 Git 추적 대상이 아닙니다.

## 향후 계획

- 회원·상품·채팅·구매·배송·정산은 각 서비스 스키마 확정 후 생성기를 추가합니다
- 성능 테스트는 생성 데이터를 준비한 뒤 nGrinder 등으로 API 부하를 검증할 수 있습니다 (본 프로젝트는 데이터 준비만 담당)
- 서비스 간 통합용 UUID는 논리 매핑과 구분하여 별도 단계에서 맞춥니다

## 검증 상태

에이전트 작업 중에는 빌드·테스트·실제 데이터 생성을 실행하지 않았습니다.
사용자는 로컬에서 `./gradlew test` 및 SMALL 생성을 직접 검증하세요.

## 문서

- `docs/analysis-payment-v1.md`
- `docs/schema-alignment.md`
- `docs/load-guide.md`
- `docs/integration-scenarios.md`
- `docs/mismatches-and-deferred.md`
- `validation/payment_post_load_checks.sql`
