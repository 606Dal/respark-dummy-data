# Integration Scenario Notes

## Current v1

Payment dummy data is for payment-service local/query/batch checks.

Logical buyer/product/trade UUIDs are **not** synchronized with other service databases.

## Future cross-service use

After member / product / purchase schemas are confirmed:

1. Add service-specific generators
2. Share one dataset mapping directory
3. Generate dependent services from the same Seed and mapping files

## Later load testing tools

nGrinder, k6, or JMeter can reuse generated UUIDs from `mapping/payments.csv` and `mapping/trades.csv`.
This project prepares data only and does not include API load scripts.
