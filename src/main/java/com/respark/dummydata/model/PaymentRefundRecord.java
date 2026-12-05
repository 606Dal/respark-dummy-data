package com.respark.dummydata.model;

import java.math.BigDecimal;
import java.time.Instant;

public final class PaymentRefundRecord {

	private final String refundUuid;
	private final String paymentUuid;
	private final BigDecimal amount;
	private final String currencyCode;
	private final RefundStatus status;
	private final String reason;
	private final String providerRefundId;
	private final String idempotencyKey;
	private final String failureReason;
	private final Instant completedAt;
	private final Instant createdAt;
	private final Instant updatedAt;

	private PaymentRefundRecord(Builder builder) {
		this.refundUuid = builder.refundUuid;
		this.paymentUuid = builder.paymentUuid;
		this.amount = builder.amount;
		this.currencyCode = builder.currencyCode;
		this.status = builder.status;
		this.reason = builder.reason;
		this.providerRefundId = builder.providerRefundId;
		this.idempotencyKey = builder.idempotencyKey;
		this.failureReason = builder.failureReason;
		this.completedAt = builder.completedAt;
		this.createdAt = builder.createdAt;
		this.updatedAt = builder.updatedAt;
	}

	public static Builder builder() {
		return new Builder();
	}

	public String getRefundUuid() {
		return refundUuid;
	}

	public String getPaymentUuid() {
		return paymentUuid;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public String getCurrencyCode() {
		return currencyCode;
	}

	public RefundStatus getStatus() {
		return status;
	}

	public String getReason() {
		return reason;
	}

	public String getProviderRefundId() {
		return providerRefundId;
	}

	public String getIdempotencyKey() {
		return idempotencyKey;
	}

	public String getFailureReason() {
		return failureReason;
	}

	public Instant getCompletedAt() {
		return completedAt;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public static final class Builder {
		private String refundUuid;
		private String paymentUuid;
		private BigDecimal amount;
		private String currencyCode = "USD";
		private RefundStatus status;
		private String reason;
		private String providerRefundId;
		private String idempotencyKey;
		private String failureReason;
		private Instant completedAt;
		private Instant createdAt;
		private Instant updatedAt;

		public Builder refundUuid(String refundUuid) {
			this.refundUuid = refundUuid;
			return this;
		}

		public Builder paymentUuid(String paymentUuid) {
			this.paymentUuid = paymentUuid;
			return this;
		}

		public Builder amount(BigDecimal amount) {
			this.amount = amount;
			return this;
		}

		public Builder currencyCode(String currencyCode) {
			this.currencyCode = currencyCode;
			return this;
		}

		public Builder status(RefundStatus status) {
			this.status = status;
			return this;
		}

		public Builder reason(String reason) {
			this.reason = reason;
			return this;
		}

		public Builder providerRefundId(String providerRefundId) {
			this.providerRefundId = providerRefundId;
			return this;
		}

		public Builder idempotencyKey(String idempotencyKey) {
			this.idempotencyKey = idempotencyKey;
			return this;
		}

		public Builder failureReason(String failureReason) {
			this.failureReason = failureReason;
			return this;
		}

		public Builder completedAt(Instant completedAt) {
			this.completedAt = completedAt;
			return this;
		}

		public Builder createdAt(Instant createdAt) {
			this.createdAt = createdAt;
			return this;
		}

		public Builder updatedAt(Instant updatedAt) {
			this.updatedAt = updatedAt;
			return this;
		}

		public PaymentRefundRecord build() {
			return new PaymentRefundRecord(this);
		}
	}
}
