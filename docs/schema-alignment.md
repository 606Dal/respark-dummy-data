# Schema Alignment Checklist (payment v1)

Compared against:

- `backend-payment/docs/database/payment-current.sql`
- `PaymentEntity`, `PaymentRefundEntity`, `PaymentStatusLogEntity`
- Checkout Session 흐름 (`provider_session_id`, generated `active_trade_uuid`)

## payment

Inserted columns only (no `id`, no generated `active_trade_uuid`):

`payment_uuid`, `trade_uuid`, `buyer_uuid`, `product_uuid`, `amount`, `currency_code`,
`method_code`, `status`, `provider_name`, `provider_session_id`, `provider_intent_id`, `provider_charge_id`,
`product_name_snapshot`, `terms_code`, `terms_version`, `terms_agreed_at`, `idempotency_key`,
`approved_at`, `failed_at`, `canceled_at`, `failure_code`, `failure_reason`, `version`,
`created_at`, `updated_at`

`active_trade_uuid` is GENERATED ALWAYS from `status` and `trade_uuid`. INSERT/CSV must omit it.

Checkout Session identifiers:

- READY: `provider_session_id`, `provider_intent_id`, `provider_charge_id` are NULL
- PROCESSING: `provider_session_id` required; intent is attached later on approval
- SUCCEEDED / REFUNDED: session, intent, and charge are required
- Dummy provider ids use `cs_dummy_`, `pi_dummy_`, `ch_dummy_`, `re_dummy_` prefixes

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
