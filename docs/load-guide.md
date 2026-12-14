# Load Guide (MySQL)

Dummy-data only writes files. It does not connect to a database.

Encoding: UTF-8  
Timestamps: UTC `yyyy-MM-dd HH:mm:ss.SSSSSS`  
CSV null marker: unquoted `\N`  
CSV non-null fields: always double-quoted, with `\` escapes (`\\`, `\"`, `\n`, `\r`, `\t`)

## Recommended order

1. Confirm `output/<datasetId>/SUCCESS` exists
2. Review `manifest.properties`
3. Load SQL in order:
   - `sql/01_payment.sql`
   - `sql/02_payment_status_log.sql`
   - `sql/03_payment_refund.sql`
4. Run checks in `validation/payment_post_load_checks.sql`
5. To remove only this dataset, run cleanup scripts in order:
   - `cleanup/01_delete_payment_refund_*.sql`
   - `cleanup/02_delete_payment_status_log_*.sql`
   - `cleanup/03_delete_payment_*.sql`

## CSV / LOAD DATA

```sql
LOAD DATA LOCAL INFILE 'payment.csv'
INTO TABLE payment
CHARACTER SET utf8mb4
FIELDS TERMINATED BY ','
OPTIONALLY ENCLOSED BY '"'
ESCAPED BY '\\'
LINES TERMINATED BY '\n'
IGNORE 1 LINES
(payment_uuid, trade_uuid, buyer_uuid, product_uuid, amount, currency_code, method_code, status,
 provider_name, provider_session_id, provider_intent_id, provider_charge_id, product_name_snapshot, terms_code, terms_version,
 terms_agreed_at, idempotency_key, approved_at, failed_at, canceled_at, failure_code, failure_reason,
 version, created_at, updated_at);
```

Use the same `FIELDS` / `ESCAPED BY '\\'` options for `payment_status_log.csv` and `payment_refund.csv`.

Do not load `active_trade_uuid`. MySQL computes that generated column from `status` and `trade_uuid`.
Do not load `payment_webhook` or `outbox_event` from this generator. Pending outbox rows would be published by the payment scheduler.

## Safety

- Do not use TRUNCATE
- Do not use unconditional DELETE
- Do not disable foreign key checks to bypass integrity
- Keep dataset folders so cleanup UUID lists remain available
- Failed runs leave markers under `output/.tmp/` and never replace an existing final dataset
- Promotion uses atomic directory rename only (no copy/overwrite fallback)
- Do not load a dataset directory unless `SUCCESS` exists
