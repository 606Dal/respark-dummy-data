# Schema Alignment Checklist (payment v1)

Compared against:

- `reference/database/payment-current.sql`
- `PaymentEntity`, `PaymentRefundEntity`, `PaymentStatusLogEntity`

## payment

Inserted columns only (no `id`):

`payment_uuid`, `trade_uuid`, `buyer_uuid`, `product_uuid`, `amount`, `currency_code`,
`method_code`, `status`, `provider_name`, `provider_intent_id`, `provider_charge_id`,
`product_name_snapshot`, `terms_code`, `terms_version`, `terms_agreed_at`, `idempotency_key`,
`approved_at`, `failed_at`, `canceled_at`, `failure_code`, `failure_reason`, `version`,
`created_at`, `updated_at`

## payment_status_log

No `id`:

`payment_uuid`, `previous_status`, `current_status`, `change_source`, `reason`, `created_at`

## payment_refund

No `id`:

`refund_uuid`, `payment_uuid`, `amount`, `currency_code`, `status`, `reason`,
`provider_refund_id`, `idempotency_key`, `failure_reason`, `completed_at`, `created_at`, `updated_at`

## Status values

Payment: READY, PROCESSING, SUCCEEDED, FAILED, CANCELED, REFUNDED  
Refund: READY, PROCESSING, SUCCEEDED, FAILED  
Change source: USER, SYSTEM, WEBHOOK, ADMIN, BATCH
