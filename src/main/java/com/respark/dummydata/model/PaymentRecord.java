package com.respark.dummydata.model;

import java.math.BigDecimal;
import java.time.Instant;

public final class PaymentRecord {

	private final String paymentUuid;
	private final String tradeUuid;
	private final String buyerUuid;
	private final String productUuid;
	private final BigDecimal amount;
	private final String currencyCode;
	private final PaymentMethod methodCode;
	private final PaymentStatus status;
	private final String providerName;
	private final String providerSessionId;
	private final String providerIntentId;
	private final String providerChargeId;
	private final String productNameSnapshot;
	private final String termsCode;
	private final String termsVersion;
	private final Instant termsAgreedAt;
	private final String idempotencyKey;
	private final Instant approvedAt;
	private final Instant failedAt;
	private final Instant canceledAt;
	private final String failureCode;
	private final String failureReason;
	private final long version;
	private final Instant createdAt;
	private final Instant updatedAt;

	private PaymentRecord(Builder builder) {
		this.paymentUuid = builder.paymentUuid;
		this.tradeUuid = builder.tradeUuid;
		this.buyerUuid = builder.buyerUuid;
		this.productUuid = builder.productUuid;
		this.amount = builder.amount;
		this.currencyCode = builder.currencyCode;
		this.methodCode = builder.methodCode;
		this.status = builder.status;
		this.providerName = builder.providerName;
		this.providerSessionId = builder.providerSessionId;
		this.providerIntentId = builder.providerIntentId;
		this.providerChargeId = builder.providerChargeId;
		this.productNameSnapshot = builder.productNameSnapshot;
		this.termsCode = builder.termsCode;
		this.termsVersion = builder.termsVersion;
		this.termsAgreedAt = builder.termsAgreedAt;
		this.idempotencyKey = builder.idempotencyKey;
		this.approvedAt = builder.approvedAt;
		this.failedAt = builder.failedAt;
		this.canceledAt = builder.canceledAt;
		this.failureCode = builder.failureCode;
		this.failureReason = builder.failureReason;
		this.version = builder.version;
		this.createdAt = builder.createdAt;
		this.updatedAt = builder.updatedAt;
	}

	public static Builder builder() {
		return new Builder();
	}

	public String getPaymentUuid() {
		return paymentUuid;
	}

	public String getTradeUuid() {
		return tradeUuid;
	}

	public String getBuyerUuid() {
		return buyerUuid;
	}

	public String getProductUuid() {
		return productUuid;
	}

	public BigDecimal getAmount() {
		return amount;
	}

	public String getCurrencyCode() {
		return currencyCode;
	}

	public PaymentMethod getMethodCode() {
		return methodCode;
	}

	public PaymentStatus getStatus() {
		return status;
	}

	public String getProviderName() {
		return providerName;
	}

	public String getProviderSessionId() {
		return providerSessionId;
	}

	public String getProviderIntentId() {
		return providerIntentId;
	}

	public String getProviderChargeId() {
		return providerChargeId;
	}

	public String getProductNameSnapshot() {
		return productNameSnapshot;
	}

	public String getTermsCode() {
		return termsCode;
	}

	public String getTermsVersion() {
		return termsVersion;
	}

	public Instant getTermsAgreedAt() {
		return termsAgreedAt;
	}

	public String getIdempotencyKey() {
		return idempotencyKey;
	}

	public Instant getApprovedAt() {
		return approvedAt;
	}

	public Instant getFailedAt() {
		return failedAt;
	}

	public Instant getCanceledAt() {
		return canceledAt;
	}

	public String getFailureCode() {
		return failureCode;
	}

	public String getFailureReason() {
		return failureReason;
	}

	public long getVersion() {
		return version;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public static final class Builder {
		private String paymentUuid;
		private String tradeUuid;
		private String buyerUuid;
		private String productUuid;
		private BigDecimal amount;
		private String currencyCode = "USD";
		private PaymentMethod methodCode = PaymentMethod.CARD;
		private PaymentStatus status;
		private String providerName = "STRIPE";
		private String providerSessionId;
		private String providerIntentId;
		private String providerChargeId;
		private String productNameSnapshot;
		private String termsCode = "PAYMENT";
		private String termsVersion = "1.0";
		private Instant termsAgreedAt;
		private String idempotencyKey;
		private Instant approvedAt;
		private Instant failedAt;
		private Instant canceledAt;
		private String failureCode;
		private String failureReason;
		private long version = 0L;
		private Instant createdAt;
		private Instant updatedAt;

		public Builder paymentUuid(String paymentUuid) {
			this.paymentUuid = paymentUuid;
			return this;
		}

		public Builder tradeUuid(String tradeUuid) {
			this.tradeUuid = tradeUuid;
			return this;
		}

		public Builder buyerUuid(String buyerUuid) {
			this.buyerUuid = buyerUuid;
			return this;
		}

		public Builder productUuid(String productUuid) {
			this.productUuid = productUuid;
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

		public Builder methodCode(PaymentMethod methodCode) {
			this.methodCode = methodCode;
			return this;
		}

		public Builder status(PaymentStatus status) {
			this.status = status;
			return this;
		}

		public Builder providerName(String providerName) {
			this.providerName = providerName;
			return this;
		}

		public Builder providerSessionId(String providerSessionId) {
			this.providerSessionId = providerSessionId;
			return this;
		}

		public Builder providerIntentId(String providerIntentId) {
			this.providerIntentId = providerIntentId;
			return this;
		}

		public Builder providerChargeId(String providerChargeId) {
			this.providerChargeId = providerChargeId;
			return this;
		}

		public Builder productNameSnapshot(String productNameSnapshot) {
			this.productNameSnapshot = productNameSnapshot;
			return this;
		}

		public Builder termsCode(String termsCode) {
			this.termsCode = termsCode;
			return this;
		}

		public Builder termsVersion(String termsVersion) {
			this.termsVersion = termsVersion;
			return this;
		}

		public Builder termsAgreedAt(Instant termsAgreedAt) {
			this.termsAgreedAt = termsAgreedAt;
			return this;
		}

		public Builder idempotencyKey(String idempotencyKey) {
			this.idempotencyKey = idempotencyKey;
			return this;
		}

		public Builder approvedAt(Instant approvedAt) {
			this.approvedAt = approvedAt;
			return this;
		}

		public Builder failedAt(Instant failedAt) {
			this.failedAt = failedAt;
			return this;
		}

		public Builder canceledAt(Instant canceledAt) {
			this.canceledAt = canceledAt;
			return this;
		}

		public Builder failureCode(String failureCode) {
			this.failureCode = failureCode;
			return this;
		}

		public Builder failureReason(String failureReason) {
			this.failureReason = failureReason;
			return this;
		}

		public Builder version(long version) {
			this.version = version;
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

		public PaymentRecord build() {
			return new PaymentRecord(this);
		}
	}
}
