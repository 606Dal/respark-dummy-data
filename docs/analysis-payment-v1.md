# Payment Dummy Data Analysis (v1)

## Confirmed sources

- `backend-payment/docs/database/payment-current.sql`
- `backend-payment` domain models and JPA entities
- Checkout Session columns (`provider_session_id`, generated `active_trade_uuid`)
- Payment design rules and API notes under `reference/`

## Generated tables

| Table | Generated | Notes |
| --- | --- | --- |
| `payment` | Yes | No `id` column in INSERT |
| `payment_status_log` | Yes | Chain ends at final payment status |
| `payment_refund` | Yes | Full refund only, USD only |
| `payment_webhook` | No | Historical webhook rows are unnecessary for ledger fixtures and must not collide with live Stripe event ids |
| `outbox_event` | No | PENDING/FAILED rows would be claimed by the outbox scheduler and publish Kafka events |
| `processed_event` | No | Out of current payment scope |

## Logical UUID mapping

Buyer / seller / product / trade UUIDs are generated for payment-service standalone tests only.

They are stored under `output/<datasetId>/mapping/` and are **not** cross-service integration fixtures.

## Refund scenarios covered

- SUCCEEDED with no refund
- Refund READY / PROCESSING / FAILED / SUCCEEDED
- Refund FAILED then retry READY
- Refund FAILED then retry SUCCEEDED (payment becomes REFUNDED)

## Payment retry

- FAILED then new SUCCEEDED payment for the same `trade_uuid`
- CANCELED then new SUCCEEDED payment for the same `trade_uuid`
- Distinct `payment_uuid`, `idempotency_key`, `provider_intent_id`

## Identifier reproducibility

Generated UUIDs / idempotency keys / provider ids include `datasetId` and `seed`.
Different dataset ids never collide even when seed matches.
