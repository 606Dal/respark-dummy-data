# Mismatches And Deferred Scope

## Intentionally deferred in v1

- Member / address / payout account generators
- Product / category / image generators
- Chat generators
- Purchase / delivery / settlement generators
- `payment_webhook`, `outbox_event`, `processed_event` rows

These are deferred because schemas may still change or delivery design is not finalized. This document does **not** assert that missing local repositories mean services are unimplemented elsewhere.

## Naming notes

- Official trade identifier is `trade_uuid` / `tradeUuid`.
- Older notes may mention `purchaseUuid`; dummy-data uses `trade_uuid` only.
- Logical UUID pools are for payment standalone testing, not cross-service integration.
- Scenario preset weights are trade-level mixes; final payment-status row percentages can differ when retry scenarios emit two payments.
- `manifest.generatedAt` is wall-clock metadata and is outside data reproducibility.

## Schema alignment

INSERT statements omit AUTO_INCREMENT `id`.

`version`, `created_at`, and `updated_at` are written explicitly for reproducible timelines.
