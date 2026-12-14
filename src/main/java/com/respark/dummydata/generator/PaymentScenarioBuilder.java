package com.respark.dummydata.generator;

import com.respark.dummydata.config.PaymentScenarioType;
import com.respark.dummydata.model.PaymentChangeSource;
import com.respark.dummydata.model.PaymentMethod;
import com.respark.dummydata.model.PaymentRecord;
import com.respark.dummydata.model.PaymentRefundRecord;
import com.respark.dummydata.model.PaymentStatus;
import com.respark.dummydata.model.PaymentStatusLogRecord;
import com.respark.dummydata.model.RefundStatus;
import com.respark.dummydata.model.TradeBundle;
import com.respark.dummydata.util.SeededRandom;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import net.datafaker.Faker;

/**
 * Builds one trade's payment/refund/status-log rows with a single shared timeline.
 */
public final class PaymentScenarioBuilder {

	private static final int MIN_CENTS = 50; // Stripe USD minimum $0.50; generator still starts at $1.00
	private static final int MAX_CENTS = 100_000_000; // $1,000,000.00

	private final SeededRandom random;
	private final Faker faker;
	private final TimelineFactory timeline;

	public PaymentScenarioBuilder(SeededRandom random, Faker faker, TimelineFactory timeline) {
		this.random = random;
		this.faker = faker;
		this.timeline = timeline;
	}

	public TradeBundle build(
			PaymentScenarioType scenario,
			String tradeUuid,
			String buyerUuid,
			String sellerUuid,
			String productUuid) {
		TradeBundle bundle = new TradeBundle(tradeUuid, buyerUuid, sellerUuid, productUuid, scenario);
		Instant createdAt = timeline.tradeCreatedAt();
		BigDecimal amount = nextAmount();
		String productName = nextProductName();
		PaymentMethod method = nextMethod();

		switch (scenario) {
			case READY -> addTerminal(bundle, createdAt, amount, productName, method, PaymentStatus.READY, "pay");
			case PROCESSING ->
				addTerminal(bundle, createdAt, amount, productName, method, PaymentStatus.PROCESSING, "pay");
			case SUCCEEDED_NO_REFUND ->
				addTerminal(bundle, createdAt, amount, productName, method, PaymentStatus.SUCCEEDED, "pay");
			case FAILED -> addTerminal(bundle, createdAt, amount, productName, method, PaymentStatus.FAILED, "pay");
			case CANCELED ->
				addTerminal(bundle, createdAt, amount, productName, method, PaymentStatus.CANCELED, "pay");
			case FAILED_THEN_RETRY_SUCCEEDED -> {
				PaymentRecord failed =
						addTerminal(bundle, createdAt, amount, productName, method, PaymentStatus.FAILED, "pay_attempt1");
				Instant retryAt = timeline.plusMinutes(failed.getUpdatedAt(), 5, 180);
				addTerminal(bundle, retryAt, amount, productName, method, PaymentStatus.SUCCEEDED, "pay_attempt2");
			}
			case CANCELED_THEN_RETRY_SUCCEEDED -> {
				PaymentRecord canceled = addTerminal(
						bundle, createdAt, amount, productName, method, PaymentStatus.CANCELED, "pay_attempt1");
				Instant retryAt = timeline.plusMinutes(canceled.getUpdatedAt(), 5, 180);
				addTerminal(bundle, retryAt, amount, productName, method, PaymentStatus.SUCCEEDED, "pay_attempt2");
			}
			case REFUND_READY -> {
				PaymentRecord payment =
						addTerminal(bundle, createdAt, amount, productName, method, PaymentStatus.SUCCEEDED, "pay");
				addRefund(bundle, payment, RefundStatus.READY, timeline.plusMinutes(payment.getApprovedAt(), 10, 240));
			}
			case REFUND_PROCESSING -> {
				PaymentRecord payment =
						addTerminal(bundle, createdAt, amount, productName, method, PaymentStatus.SUCCEEDED, "pay");
				addRefund(
						bundle,
						payment,
						RefundStatus.PROCESSING,
						timeline.plusMinutes(payment.getApprovedAt(), 10, 240));
			}
			case REFUND_FAILED -> {
				PaymentRecord payment =
						addTerminal(bundle, createdAt, amount, productName, method, PaymentStatus.SUCCEEDED, "pay");
				addRefund(bundle, payment, RefundStatus.FAILED, timeline.plusMinutes(payment.getApprovedAt(), 10, 240));
			}
			case REFUND_SUCCEEDED -> {
				PaymentRecord payment =
						addTerminal(bundle, createdAt, amount, productName, method, PaymentStatus.SUCCEEDED, "pay");
				Instant refundAt = timeline.plusMinutes(payment.getApprovedAt(), 30, 7 * 24 * 60);
				PaymentRefundRecord refund = addRefund(bundle, payment, RefundStatus.SUCCEEDED, refundAt);
				markPaymentRefunded(bundle, payment, refund.getCompletedAt());
			}
			case REFUND_FAILED_THEN_RETRY -> {
				PaymentRecord payment =
						addTerminal(bundle, createdAt, amount, productName, method, PaymentStatus.SUCCEEDED, "pay");
				Instant firstAt = timeline.plusMinutes(payment.getApprovedAt(), 10, 120);
				addRefund(bundle, payment, RefundStatus.FAILED, firstAt);
				addRefund(bundle, payment, RefundStatus.READY, timeline.plusMinutes(firstAt, 5, 180));
			}
			case REFUND_FAILED_THEN_RETRY_SUCCEEDED -> {
				PaymentRecord payment =
						addTerminal(bundle, createdAt, amount, productName, method, PaymentStatus.SUCCEEDED, "pay");
				Instant firstAt = timeline.plusMinutes(payment.getApprovedAt(), 10, 120);
				addRefund(bundle, payment, RefundStatus.FAILED, firstAt);
				Instant secondAt = timeline.plusMinutes(firstAt, 5, 180);
				PaymentRefundRecord second = addRefund(bundle, payment, RefundStatus.SUCCEEDED, secondAt);
				markPaymentRefunded(bundle, payment, second.getCompletedAt());
			}
			default -> throw new IllegalStateException("Unhandled scenario: " + scenario);
		}
		return bundle;
	}

	private PaymentRecord addTerminal(
			TradeBundle bundle,
			Instant createdAt,
			BigDecimal amount,
			String productName,
			PaymentMethod method,
			PaymentStatus finalStatus,
			String keyPrefix) {
		List<Transition> transitions = buildTransitions(createdAt, finalStatus);
		PaymentRecord payment = createPaymentFromTransitions(
				bundle, amount, productName, method, finalStatus, keyPrefix, transitions);
		for (Transition transition : transitions) {
			bundle.addStatusLog(new PaymentStatusLogRecord(
					payment.getPaymentUuid(),
					transition.previous(),
					transition.current(),
					transition.source(),
					transition.reason(),
					transition.at()));
		}
		return payment;
	}

	private List<Transition> buildTransitions(Instant createdAt, PaymentStatus finalStatus) {
		List<Transition> transitions = new ArrayList<>();
		transitions.add(new Transition(
				null, PaymentStatus.READY, PaymentChangeSource.USER, "Payment created", createdAt));
		if (finalStatus == PaymentStatus.READY) {
			return transitions;
		}

		Instant processingAt = timeline.plusMinutes(createdAt, 1, 20);
		transitions.add(new Transition(
				PaymentStatus.READY,
				PaymentStatus.PROCESSING,
				PaymentChangeSource.SYSTEM,
				"Checkout session attached",
				processingAt));
		if (finalStatus == PaymentStatus.PROCESSING) {
			return transitions;
		}

		Instant terminalAt = timeline.plusMinutes(processingAt, 1, 40);
		PaymentChangeSource source =
				finalStatus == PaymentStatus.CANCELED ? PaymentChangeSource.USER : PaymentChangeSource.WEBHOOK;
		String reason = switch (finalStatus) {
			case SUCCEEDED, REFUNDED -> "Payment approved";
			case FAILED -> "Payment failed";
			case CANCELED -> "Payment canceled before approval";
			default -> "Status updated";
		};
		PaymentStatus logged = finalStatus == PaymentStatus.REFUNDED ? PaymentStatus.SUCCEEDED : finalStatus;
		transitions.add(new Transition(PaymentStatus.PROCESSING, logged, source, reason, terminalAt));
		return transitions;
	}

	private PaymentRecord createPaymentFromTransitions(
			TradeBundle bundle,
			BigDecimal amount,
			String productName,
			PaymentMethod method,
			PaymentStatus finalStatus,
			String keyPrefix,
			List<Transition> transitions) {
		Instant createdAt = transitions.get(0).at();
		Instant updatedAt = transitions.get(transitions.size() - 1).at();
		Instant processingAt = findTime(transitions, PaymentStatus.PROCESSING);
		Instant succeededAt = findTime(transitions, PaymentStatus.SUCCEEDED);
		Instant failedAt = findTime(transitions, PaymentStatus.FAILED);
		Instant canceledAt = findTime(transitions, PaymentStatus.CANCELED);

		Instant termsAgreedAt = timeline.plusMinutes(createdAt.minusSeconds(300), 1, 10);
		// Checkout Session 연결 시 READY → PROCESSING. Intent는 승인 Webhook에서만 붙는다.
		boolean reachedProcessing = finalStatus != PaymentStatus.READY;
		String sessionId = reachedProcessing ? random.nextProviderSessionId() : null;
		boolean approved = finalStatus == PaymentStatus.SUCCEEDED || finalStatus == PaymentStatus.REFUNDED;
		String intentId = approved ? random.nextProviderIntentId() : null;
		String chargeId = approved ? random.nextProviderChargeId() : null;

		long version = switch (finalStatus) {
			case READY -> 0L;
			case PROCESSING -> 1L;
			case SUCCEEDED, FAILED, CANCELED -> 2L;
			case REFUNDED -> 3L;
		};

		PaymentRecord payment = PaymentRecord.builder()
				.paymentUuid(random.nextUuidString("payment"))
				.tradeUuid(bundle.getTradeUuid())
				.buyerUuid(bundle.getBuyerUuid())
				.productUuid(bundle.getProductUuid())
				.amount(amount)
				.currencyCode("USD")
				.methodCode(method)
				.status(finalStatus)
				.providerName("STRIPE")
				.providerSessionId(sessionId)
				.providerIntentId(intentId)
				.providerChargeId(chargeId)
				.productNameSnapshot(truncate(productName, 100))
				.termsCode("PAYMENT")
				.termsVersion("1.0")
				.termsAgreedAt(termsAgreedAt)
				.idempotencyKey(random.nextIdempotencyKey(keyPrefix))
				.approvedAt(succeededAt)
				.failedAt(failedAt)
				.canceledAt(canceledAt)
				.failureCode(finalStatus == PaymentStatus.FAILED ? "card_declined" : null)
				.failureReason(
						finalStatus == PaymentStatus.FAILED ? "Dummy payment declined for test coverage" : null)
				.version(version)
				.createdAt(createdAt)
				.updatedAt(updatedAt)
				.build();

		if (finalStatus != PaymentStatus.READY && processingAt == null) {
			throw new IllegalStateException("missing PROCESSING transition for " + finalStatus);
		}
		bundle.addPayment(payment);
		return payment;
	}

	private static Instant findTime(List<Transition> transitions, PaymentStatus status) {
		for (Transition transition : transitions) {
			if (transition.current() == status) {
				return transition.at();
			}
		}
		return null;
	}

	private PaymentRefundRecord addRefund(
			TradeBundle bundle, PaymentRecord payment, RefundStatus status, Instant createdAt) {
		if (payment.getStatus() != PaymentStatus.SUCCEEDED && payment.getStatus() != PaymentStatus.REFUNDED) {
			throw new IllegalStateException("Refund requires SUCCEEDED payment base");
		}
		if (payment.getApprovedAt() == null || createdAt.isBefore(payment.getApprovedAt())) {
			throw new IllegalStateException("Refund time must be at or after payment approval");
		}
		String providerRefundId = status == RefundStatus.READY ? null : random.nextProviderRefundId();
		Instant completedAt = status == RefundStatus.SUCCEEDED ? timeline.plusMinutes(createdAt, 1, 30) : null;

		PaymentRefundRecord refund = PaymentRefundRecord.builder()
				.refundUuid(random.nextUuidString("refund"))
				.paymentUuid(payment.getPaymentUuid())
				.amount(payment.getAmount())
				.currencyCode(payment.getCurrencyCode())
				.status(status)
				.reason("Buyer requested full refund")
				.providerRefundId(providerRefundId)
				.idempotencyKey(random.nextIdempotencyKey("refund"))
				.failureReason(status == RefundStatus.FAILED ? "Dummy refund rejected by provider" : null)
				.completedAt(completedAt)
				.createdAt(createdAt)
				.updatedAt(completedAt != null ? completedAt : createdAt)
				.build();
		bundle.addRefund(refund);
		return refund;
	}

	private void markPaymentRefunded(TradeBundle bundle, PaymentRecord original, Instant refundedAt) {
		if (refundedAt == null || original.getApprovedAt() == null || refundedAt.isBefore(original.getApprovedAt())) {
			throw new IllegalStateException("Refund completion must follow payment approval");
		}
		PaymentRecord refunded = PaymentRecord.builder()
				.paymentUuid(original.getPaymentUuid())
				.tradeUuid(original.getTradeUuid())
				.buyerUuid(original.getBuyerUuid())
				.productUuid(original.getProductUuid())
				.amount(original.getAmount())
				.currencyCode(original.getCurrencyCode())
				.methodCode(original.getMethodCode())
				.status(PaymentStatus.REFUNDED)
				.providerName(original.getProviderName())
				.providerSessionId(original.getProviderSessionId())
				.providerIntentId(original.getProviderIntentId())
				.providerChargeId(original.getProviderChargeId())
				.productNameSnapshot(original.getProductNameSnapshot())
				.termsCode(original.getTermsCode())
				.termsVersion(original.getTermsVersion())
				.termsAgreedAt(original.getTermsAgreedAt())
				.idempotencyKey(original.getIdempotencyKey())
				.approvedAt(original.getApprovedAt())
				.failedAt(null)
				.canceledAt(null)
				.failureCode(null)
				.failureReason(null)
				.version(original.getVersion() + 1)
				.createdAt(original.getCreatedAt())
				.updatedAt(refundedAt)
				.build();

		bundle.getPayments().removeIf(p -> p.getPaymentUuid().equals(original.getPaymentUuid()));
		bundle.addPayment(refunded);
		bundle.addStatusLog(new PaymentStatusLogRecord(
				refunded.getPaymentUuid(),
				PaymentStatus.SUCCEEDED,
				PaymentStatus.REFUNDED,
				PaymentChangeSource.SYSTEM,
				"Full refund completed",
				refundedAt));
	}

	private BigDecimal nextAmount() {
		int cents;
		if (random.nextBoolean(0.05)) {
			cents = 100_000 + random.nextInt(900_000); // $1,000.00 .. $9,999.99
		} else {
			cents = 500 + random.nextInt(99_500); // $5.00 .. $999.99
		}
		if (cents < MIN_CENTS) {
			cents = MIN_CENTS;
		}
		if (cents > MAX_CENTS) {
			cents = MAX_CENTS;
		}
		return BigDecimal.valueOf(cents, 2);
	}

	private String nextProductName() {
		String name = faker.commerce().productName();
		if (name == null || name.isBlank()) {
			name = "Used item";
		}
		return truncate(name, 100);
	}

	private PaymentMethod nextMethod() {
		PaymentMethod[] methods = PaymentMethod.values();
		if (random.nextBoolean(0.7)) {
			return PaymentMethod.CARD;
		}
		return methods[random.nextInt(methods.length)];
	}

	private static String truncate(String value, int max) {
		if (value.length() <= max) {
			return value;
		}
		return value.substring(0, max);
	}

	private record Transition(
			PaymentStatus previous,
			PaymentStatus current,
			PaymentChangeSource source,
			String reason,
			Instant at) {
	}
}
