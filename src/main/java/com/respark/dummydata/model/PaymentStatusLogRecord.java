package com.respark.dummydata.model;

import java.time.Instant;

public final class PaymentStatusLogRecord {

	private final String paymentUuid;
	private final PaymentStatus previousStatus;
	private final PaymentStatus currentStatus;
	private final PaymentChangeSource changeSource;
	private final String reason;
	private final Instant createdAt;

	public PaymentStatusLogRecord(
			String paymentUuid,
			PaymentStatus previousStatus,
			PaymentStatus currentStatus,
			PaymentChangeSource changeSource,
			String reason,
			Instant createdAt) {
		this.paymentUuid = paymentUuid;
		this.previousStatus = previousStatus;
		this.currentStatus = currentStatus;
		this.changeSource = changeSource;
		this.reason = reason;
		this.createdAt = createdAt;
	}

	public String getPaymentUuid() {
		return paymentUuid;
	}

	public PaymentStatus getPreviousStatus() {
		return previousStatus;
	}

	public PaymentStatus getCurrentStatus() {
		return currentStatus;
	}

	public PaymentChangeSource getChangeSource() {
		return changeSource;
	}

	public String getReason() {
		return reason;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
