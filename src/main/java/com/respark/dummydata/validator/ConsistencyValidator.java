package com.respark.dummydata.validator;

import com.respark.dummydata.model.PaymentRecord;
import com.respark.dummydata.model.PaymentRefundRecord;
import com.respark.dummydata.model.PaymentStatus;
import com.respark.dummydata.model.PaymentStatusLogRecord;
import com.respark.dummydata.model.RefundStatus;
import com.respark.dummydata.model.TradeBundle;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ConsistencyValidator {

	private static final Set<PaymentStatus> BLOCKING = EnumSet.of(
			PaymentStatus.READY, PaymentStatus.PROCESSING, PaymentStatus.SUCCEEDED, PaymentStatus.REFUNDED);
	private static final BigDecimal MIN_AMOUNT = new BigDecimal("0.50");
	private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000.00");

	private ConsistencyValidator() {
	}

	public static void validateBundle(TradeBundle bundle) {
		List<String> errors = new ArrayList<>();
		Set<String> paymentUuids = new HashSet<>();
		Set<String> idempotencyKeys = new HashSet<>();
		Set<String> intentIds = new HashSet<>();
		Set<String> sessionIds = new HashSet<>();
		Map<String, PaymentRecord> paymentsByUuid = new HashMap<>();

		if (bundle.getBuyerUuid().equals(bundle.getSellerUuid())) {
			errors.add("buyer and seller must differ for trade " + bundle.getTradeUuid());
		}

		long blockingCount = 0;
		for (PaymentRecord payment : bundle.getPayments()) {
			if (!paymentUuids.add(payment.getPaymentUuid())) {
				errors.add("duplicate payment_uuid " + payment.getPaymentUuid());
			}
			if (!idempotencyKeys.add(payment.getIdempotencyKey())) {
				errors.add("duplicate idempotency_key " + payment.getIdempotencyKey());
			}
			if (payment.getProviderIntentId() != null && !intentIds.add(payment.getProviderIntentId())) {
				errors.add("duplicate provider_intent_id " + payment.getProviderIntentId());
			}
			if (payment.getProviderSessionId() != null && !sessionIds.add(payment.getProviderSessionId())) {
				errors.add("duplicate provider_session_id " + payment.getProviderSessionId());
			}
			if (payment.getIdempotencyKey() != null && payment.getIdempotencyKey().length() > 120) {
				errors.add("idempotency_key longer than 120 for " + payment.getPaymentUuid());
			}
			if (!"STRIPE".equals(payment.getProviderName())) {
				errors.add("provider_name must be STRIPE");
			}
			if (!"USD".equals(payment.getCurrencyCode())) {
				errors.add("currency must be USD");
			}
			if (payment.getAmount().compareTo(MIN_AMOUNT) < 0 || payment.getAmount().compareTo(MAX_AMOUNT) > 0) {
				errors.add("amount out of range for " + payment.getPaymentUuid());
			}
			if (payment.getAmount().scale() > 2) {
				errors.add("amount scale > 2 for " + payment.getPaymentUuid());
			}
			if (payment.getProductNameSnapshot() == null || payment.getProductNameSnapshot().length() > 100) {
				errors.add("invalid product_name_snapshot for " + payment.getPaymentUuid());
			}
			if (!payment.getTradeUuid().equals(bundle.getTradeUuid())) {
				errors.add("payment trade_uuid mismatch");
			}
			validatePaymentTimestamps(payment, errors);
			if (BLOCKING.contains(payment.getStatus())) {
				blockingCount++;
			}
			paymentsByUuid.put(payment.getPaymentUuid(), payment);
		}
		if (blockingCount > 1) {
			errors.add("trade " + bundle.getTradeUuid() + " has more than one blocking payment status");
		}

		validateStatusLogs(bundle, paymentsByUuid, errors);
		validateRefunds(bundle, paymentsByUuid, errors);

		if (!errors.isEmpty()) {
			throw new IllegalStateException(String.join("; ", errors));
		}
	}

	private static void validatePaymentTimestamps(PaymentRecord payment, List<String> errors) {
		switch (payment.getStatus()) {
			case READY -> {
				if (payment.getProviderSessionId() != null) {
					errors.add("READY payment must not have provider_session_id");
				}
				if (payment.getProviderIntentId() != null) {
					errors.add("READY payment must not have provider_intent_id");
				}
				if (payment.getProviderChargeId() != null) {
					errors.add("READY payment must not have provider_charge_id");
				}
				if (payment.getApprovedAt() != null || payment.getFailedAt() != null || payment.getCanceledAt() != null) {
					errors.add("READY payment must not have terminal timestamps");
				}
			}
			case PROCESSING -> {
				if (payment.getProviderSessionId() == null) {
					errors.add("PROCESSING payment requires provider_session_id");
				}
				if (payment.getProviderChargeId() != null) {
					errors.add("PROCESSING payment must not have provider_charge_id");
				}
				if (payment.getApprovedAt() != null || payment.getFailedAt() != null || payment.getCanceledAt() != null) {
					errors.add("PROCESSING payment must not have terminal timestamps");
				}
			}
			case SUCCEEDED, REFUNDED -> {
				if (payment.getApprovedAt() == null) {
					errors.add(payment.getStatus() + " payment requires approved_at");
				}
				if (payment.getProviderSessionId() == null) {
					errors.add(payment.getStatus() + " payment requires provider_session_id");
				}
				if (payment.getProviderIntentId() == null) {
					errors.add(payment.getStatus() + " payment requires provider_intent_id");
				}
				if (payment.getProviderChargeId() == null) {
					errors.add(payment.getStatus() + " payment requires provider_charge_id");
				}
				if (payment.getFailedAt() != null || payment.getCanceledAt() != null) {
					errors.add(payment.getStatus() + " payment must not have failed_at or canceled_at");
				}
			}
			case FAILED -> {
				if (payment.getFailedAt() == null) {
					errors.add("FAILED payment requires failed_at");
				}
				if (payment.getApprovedAt() != null || payment.getCanceledAt() != null) {
					errors.add("FAILED payment must not have approved_at or canceled_at");
				}
				if (payment.getProviderChargeId() != null) {
					errors.add("FAILED payment must not have provider_charge_id");
				}
			}
			case CANCELED -> {
				if (payment.getCanceledAt() == null) {
					errors.add("CANCELED payment requires canceled_at");
				}
				if (payment.getApprovedAt() != null || payment.getFailedAt() != null) {
					errors.add("CANCELED payment must not have approved_at or failed_at");
				}
				if (payment.getProviderChargeId() != null) {
					errors.add("CANCELED payment must not have provider_charge_id");
				}
			}
			default -> {
			}
		}
	}

	private static void validateStatusLogs(
			TradeBundle bundle, Map<String, PaymentRecord> paymentsByUuid, List<String> errors) {
		Map<String, List<PaymentStatusLogRecord>> byPayment = new HashMap<>();
		for (PaymentStatusLogRecord log : bundle.getStatusLogs()) {
			byPayment.computeIfAbsent(log.getPaymentUuid(), key -> new ArrayList<>()).add(log);
			if (!paymentsByUuid.containsKey(log.getPaymentUuid())) {
				errors.add("status log references missing payment " + log.getPaymentUuid());
			}
		}
		for (PaymentRecord payment : bundle.getPayments()) {
			List<PaymentStatusLogRecord> logs = byPayment.getOrDefault(payment.getPaymentUuid(), List.of());
			if (logs.isEmpty()) {
				errors.add("missing status logs for " + payment.getPaymentUuid());
				continue;
			}
			PaymentStatusLogRecord first = logs.get(0);
			if (first.getPreviousStatus() != null || first.getCurrentStatus() != PaymentStatus.READY) {
				errors.add("first status log must be null -> READY for " + payment.getPaymentUuid());
			}
			if (!first.getCreatedAt().equals(payment.getCreatedAt())) {
				errors.add("first status log time must equal payment.created_at for " + payment.getPaymentUuid());
			}
			PaymentStatusLogRecord last = logs.get(logs.size() - 1);
			if (last.getCurrentStatus() != payment.getStatus()) {
				errors.add("final status log mismatch for " + payment.getPaymentUuid());
			}
			if (!last.getCreatedAt().equals(payment.getUpdatedAt())) {
				errors.add("final status log time must equal payment.updated_at for " + payment.getPaymentUuid());
			}
			for (int i = 1; i < logs.size(); i++) {
				PaymentStatusLogRecord previous = logs.get(i - 1);
				PaymentStatusLogRecord current = logs.get(i);
				if (current.getPreviousStatus() != previous.getCurrentStatus()) {
					errors.add("status log chain broken for " + payment.getPaymentUuid());
				}
				if (current.getCreatedAt().isBefore(previous.getCreatedAt())) {
					errors.add("status log timestamps out of order for " + payment.getPaymentUuid());
				}
			}
			assertTerminalLogMatches(payment, logs, PaymentStatus.SUCCEEDED, payment.getApprovedAt(), errors);
			assertTerminalLogMatches(payment, logs, PaymentStatus.FAILED, payment.getFailedAt(), errors);
			assertTerminalLogMatches(payment, logs, PaymentStatus.CANCELED, payment.getCanceledAt(), errors);
		}
	}

	private static void assertTerminalLogMatches(
			PaymentRecord payment,
			List<PaymentStatusLogRecord> logs,
			PaymentStatus status,
			java.time.Instant expected,
			List<String> errors) {
		if (expected == null) {
			return;
		}
		boolean matched = logs.stream()
				.anyMatch(log -> log.getCurrentStatus() == status && log.getCreatedAt().equals(expected));
		if (!matched) {
			errors.add(status + " timestamp mismatch versus status log for " + payment.getPaymentUuid());
		}
	}

	private static void validateRefunds(
			TradeBundle bundle, Map<String, PaymentRecord> paymentsByUuid, List<String> errors) {
		Set<String> refundUuids = new HashSet<>();
		Set<String> refundKeys = new HashSet<>();
		Set<String> providerRefundIds = new HashSet<>();
		Map<String, List<PaymentRefundRecord>> byPayment = new HashMap<>();

		for (PaymentRefundRecord refund : bundle.getRefunds()) {
			if (!refundUuids.add(refund.getRefundUuid())) {
				errors.add("duplicate refund_uuid " + refund.getRefundUuid());
			}
			if (!refundKeys.add(refund.getIdempotencyKey())) {
				errors.add("duplicate refund idempotency_key " + refund.getIdempotencyKey());
			}
			if (refund.getProviderRefundId() != null && !providerRefundIds.add(refund.getProviderRefundId())) {
				errors.add("duplicate provider_refund_id " + refund.getProviderRefundId());
			}
			PaymentRecord payment = paymentsByUuid.get(refund.getPaymentUuid());
			if (payment == null) {
				errors.add("refund references missing payment " + refund.getPaymentUuid());
				continue;
			}
			if (payment.getAmount().compareTo(refund.getAmount()) != 0
					|| !payment.getCurrencyCode().equals(refund.getCurrencyCode())) {
				errors.add("refund amount/currency mismatch for " + refund.getRefundUuid());
			}
			if (payment.getStatus() != PaymentStatus.SUCCEEDED && payment.getStatus() != PaymentStatus.REFUNDED) {
				errors.add("refund attached to non-approved payment " + payment.getPaymentUuid());
			}
			if (payment.getApprovedAt() == null || refund.getCreatedAt().isBefore(payment.getApprovedAt())) {
				errors.add("refund created_at before payment approved_at for " + refund.getRefundUuid());
			}
			if (refund.getStatus() == RefundStatus.SUCCEEDED) {
				if (refund.getCompletedAt() == null) {
					errors.add("SUCCEEDED refund requires completed_at");
				} else if (refund.getCompletedAt().isBefore(refund.getCreatedAt())) {
					errors.add("refund completed_at before created_at");
				}
				if (refund.getProviderRefundId() == null) {
					errors.add("SUCCEEDED refund requires provider_refund_id");
				}
			}
			if (refund.getStatus() == RefundStatus.READY && refund.getProviderRefundId() != null) {
				errors.add("READY refund must not have provider_refund_id");
			}
			if (refund.getStatus() == RefundStatus.PROCESSING && refund.getProviderRefundId() == null) {
				errors.add("PROCESSING refund requires provider_refund_id");
			}
			if (refund.getStatus() != RefundStatus.SUCCEEDED && refund.getCompletedAt() != null) {
				errors.add("non-SUCCEEDED refund must not have completed_at");
			}
			if (refund.getIdempotencyKey() != null && refund.getIdempotencyKey().length() > 120) {
				errors.add("refund idempotency_key longer than 120");
			}
			byPayment.computeIfAbsent(refund.getPaymentUuid(), key -> new ArrayList<>()).add(refund);
		}

		for (Map.Entry<String, List<PaymentRefundRecord>> entry : byPayment.entrySet()) {
			PaymentRecord payment = paymentsByUuid.get(entry.getKey());
			List<PaymentRefundRecord> refunds = entry.getValue();
			long nonFailedBlocking = refunds.stream()
					.filter(r -> r.getStatus() != RefundStatus.FAILED)
					.count();
			if (nonFailedBlocking > 1) {
				errors.add("payment " + entry.getKey() + " has multiple active refunds");
			}
			if (payment.getStatus() == PaymentStatus.REFUNDED) {
				boolean succeeded = refunds.stream().anyMatch(r -> r.getStatus() == RefundStatus.SUCCEEDED);
				if (!succeeded) {
					errors.add("REFUNDED payment missing SUCCEEDED refund: " + entry.getKey());
				}
			}
		}
	}
}
