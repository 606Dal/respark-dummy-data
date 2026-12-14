-- Post-load consistency checks for payment dummy data.
-- Replace the UUID list placeholders with values from mapping/*.csv of a dataset.
-- Do not run against production without reviewing the target dataset.

-- 1) Orphan status logs
SELECT l.payment_uuid, COUNT(*) AS log_count
FROM payment_status_log l
LEFT JOIN payment p ON p.payment_uuid = l.payment_uuid
WHERE p.payment_uuid IS NULL
GROUP BY l.payment_uuid;

-- 2) Orphan refunds
SELECT r.refund_uuid, r.payment_uuid
FROM payment_refund r
LEFT JOIN payment p ON p.payment_uuid = r.payment_uuid
WHERE p.payment_uuid IS NULL;

-- 3) Refund amount/currency mismatch
SELECT r.refund_uuid, r.payment_uuid, r.amount AS refund_amount, p.amount AS payment_amount
FROM payment_refund r
JOIN payment p ON p.payment_uuid = r.payment_uuid
WHERE r.amount <> p.amount
   OR r.currency_code <> p.currency_code;

-- 4) REFUNDED payments without succeeded refund
SELECT p.payment_uuid
FROM payment p
WHERE p.status = 'REFUNDED'
  AND NOT EXISTS (
      SELECT 1
      FROM payment_refund r
      WHERE r.payment_uuid = p.payment_uuid
        AND r.status = 'SUCCEEDED'
  );

-- 5) Non-USD currency (should be empty)
SELECT payment_uuid, currency_code
FROM payment
WHERE currency_code <> 'USD';

-- 6) Amount range violations (should be empty)
SELECT payment_uuid, amount
FROM payment
WHERE amount <= 0 OR amount > 1000000.00;

-- 7) Duplicate active trade slots (should be empty)
SELECT trade_uuid, COUNT(*) AS active_count
FROM payment
WHERE status IN ('READY', 'PROCESSING', 'SUCCEEDED', 'REFUNDED')
GROUP BY trade_uuid
HAVING COUNT(*) > 1;

-- 8) Duplicate non-null checkout session ids (should be empty)
SELECT provider_name, provider_session_id, COUNT(*) AS session_count
FROM payment
WHERE provider_session_id IS NOT NULL
GROUP BY provider_name, provider_session_id
HAVING COUNT(*) > 1;

-- 9) Duplicate idempotency keys (should be empty)
SELECT idempotency_key, COUNT(*) AS key_count
FROM payment
GROUP BY idempotency_key
HAVING COUNT(*) > 1;

-- 10) Status timestamp mismatches (should be empty)
SELECT payment_uuid, status, approved_at, failed_at, canceled_at
FROM payment
WHERE (status IN ('SUCCEEDED', 'REFUNDED') AND (approved_at IS NULL OR failed_at IS NOT NULL OR canceled_at IS NOT NULL))
   OR (status = 'FAILED' AND (failed_at IS NULL OR approved_at IS NOT NULL OR canceled_at IS NOT NULL))
   OR (status = 'CANCELED' AND (canceled_at IS NULL OR approved_at IS NOT NULL OR failed_at IS NOT NULL))
   OR (status IN ('READY', 'PROCESSING') AND (approved_at IS NOT NULL OR failed_at IS NOT NULL OR canceled_at IS NOT NULL));

-- 11) Checkout session / intent / charge consistency (should be empty)
SELECT payment_uuid, status, provider_session_id, provider_intent_id, provider_charge_id
FROM payment
WHERE (status = 'READY' AND (provider_session_id IS NOT NULL OR provider_intent_id IS NOT NULL OR provider_charge_id IS NOT NULL))
   OR (status = 'PROCESSING' AND (provider_session_id IS NULL OR provider_charge_id IS NOT NULL))
   OR (status IN ('SUCCEEDED', 'REFUNDED')
        AND (provider_session_id IS NULL OR provider_intent_id IS NULL OR provider_charge_id IS NULL));

-- 12) SUCCEEDED refund without completed_at (should be empty)
SELECT refund_uuid, payment_uuid, status, completed_at
FROM payment_refund
WHERE status = 'SUCCEEDED' AND completed_at IS NULL;

-- 13) Inserted generated column must not be supplied by dummy SQL.
-- active_trade_uuid is GENERATED ALWAYS and is computed from status/trade_uuid.
