package com.respark.dummydata.config;

/**
 * Trade-level payment scenario. Weights control scenario mix among trades,
 * not the exact final payment-status percentage across all payment rows.
 */
public enum PaymentScenarioType {
	READY,
	PROCESSING,
	SUCCEEDED_NO_REFUND,
	FAILED,
	CANCELED,
	FAILED_THEN_RETRY_SUCCEEDED,
	CANCELED_THEN_RETRY_SUCCEEDED,
	REFUND_READY,
	REFUND_PROCESSING,
	REFUND_FAILED,
	REFUND_SUCCEEDED,
	REFUND_FAILED_THEN_RETRY,
	REFUND_FAILED_THEN_RETRY_SUCCEEDED
}
