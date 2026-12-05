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
