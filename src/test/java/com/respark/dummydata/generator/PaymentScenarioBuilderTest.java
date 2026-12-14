package com.respark.dummydata.generator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.respark.dummydata.config.GenerationConfig;
import com.respark.dummydata.config.PaymentScenarioType;
import com.respark.dummydata.model.PaymentStatus;
import com.respark.dummydata.model.RefundStatus;
import com.respark.dummydata.model.TradeBundle;
import com.respark.dummydata.util.SeededRandom;
import com.respark.dummydata.validator.ConsistencyValidator;
import java.math.BigDecimal;
import java.util.Locale;
import net.datafaker.Faker;
import net.datafaker.service.RandomService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class PaymentScenarioBuilderTest {

	private PaymentScenarioBuilder builder;

	@BeforeEach
	void setUp() {
		SeededRandom random = new SeededRandom("scenario-test", 7L);
		GenerationConfig config = GenerationConfig.builder()
				.presetName("test")
				.datasetId("scenario-test")
				.seed(7L)
				.products(10)
				.payments(10)
				.buyers(5)
				.sellers(3)
				.locale(Locale.US)
				.build();
		builder = new PaymentScenarioBuilder(
				random,
				new Faker(Locale.US, new RandomService(random.getRandom())),
				new TimelineFactory(config, random));
	}

	@ParameterizedTest
	@EnumSource(PaymentScenarioType.class)
	void everyScenarioIsConsistent(PaymentScenarioType type) {
		TradeBundle bundle = builder.build(
				type,
				"11111111-1111-1111-1111-111111111111",
				"22222222-2222-2222-2222-222222222222",
				"33333333-3333-3333-3333-333333333333",
				"44444444-4444-4444-4444-444444444444");
		ConsistencyValidator.validateBundle(bundle);
		assertAmountScale(bundle);
	}

	@Test
	void refundSucceededMarksPaymentRefunded() {
		TradeBundle bundle = build(PaymentScenarioType.REFUND_SUCCEEDED);
		assertEquals(PaymentStatus.REFUNDED, bundle.getPayments().get(0).getStatus());
		assertTrue(bundle.getRefunds().stream().anyMatch(r -> r.getStatus() == RefundStatus.SUCCEEDED));
	}

	@Test
	void refundRequestKeepsPaymentSucceeded() {
		TradeBundle bundle = build(PaymentScenarioType.REFUND_READY);
		assertEquals(PaymentStatus.SUCCEEDED, bundle.getPayments().get(0).getStatus());
		assertEquals(RefundStatus.READY, bundle.getRefunds().get(0).getStatus());
	}

	@Test
	void failedThenRetryCreatesTwoPayments() {
		TradeBundle bundle = build(PaymentScenarioType.FAILED_THEN_RETRY_SUCCEEDED);
		assertEquals(2, bundle.getPayments().size());
		assertEquals(PaymentStatus.FAILED, bundle.getPayments().get(0).getStatus());
		assertEquals(PaymentStatus.SUCCEEDED, bundle.getPayments().get(1).getStatus());
	}

	@Test
	void canceledThenRetryCreatesTwoPayments() {
		TradeBundle bundle = build(PaymentScenarioType.CANCELED_THEN_RETRY_SUCCEEDED);
		assertEquals(2, bundle.getPayments().size());
		assertEquals(PaymentStatus.CANCELED, bundle.getPayments().get(0).getStatus());
		assertEquals(PaymentStatus.SUCCEEDED, bundle.getPayments().get(1).getStatus());
	}

	@Test
	void processingUsesCheckoutSessionWithoutIntent() {
		TradeBundle bundle = build(PaymentScenarioType.PROCESSING);
		var payment = bundle.getPayments().get(0);
		assertEquals(PaymentStatus.PROCESSING, payment.getStatus());
		assertTrue(payment.getProviderSessionId() != null && payment.getProviderSessionId().startsWith("cs_dummy_"));
		assertEquals(null, payment.getProviderIntentId());
		assertEquals(null, payment.getProviderChargeId());
	}

	@Test
	void succeededRequiresSessionIntentAndCharge() {
		TradeBundle bundle = build(PaymentScenarioType.SUCCEEDED_NO_REFUND);
		var payment = bundle.getPayments().get(0);
		assertTrue(payment.getProviderSessionId().startsWith("cs_dummy_"));
		assertTrue(payment.getProviderIntentId().startsWith("pi_dummy_"));
		assertTrue(payment.getProviderChargeId().startsWith("ch_dummy_"));
	}

	@Test
	void readyHasNoProviderIdentifiers() {
		TradeBundle bundle = build(PaymentScenarioType.READY);
		var payment = bundle.getPayments().get(0);
		assertEquals(null, payment.getProviderSessionId());
		assertEquals(null, payment.getProviderIntentId());
		assertEquals(null, payment.getProviderChargeId());
	}

	@Test
	void statusLogTimesMatchPaymentFields() {
		TradeBundle bundle = build(PaymentScenarioType.SUCCEEDED_NO_REFUND);
		var payment = bundle.getPayments().get(0);
		var first = bundle.getStatusLogs().get(0);
		var last = bundle.getStatusLogs().get(bundle.getStatusLogs().size() - 1);
		assertEquals(payment.getCreatedAt(), first.getCreatedAt());
		assertEquals(payment.getUpdatedAt(), last.getCreatedAt());
		assertEquals(payment.getApprovedAt(), last.getCreatedAt());
	}

	private TradeBundle build(PaymentScenarioType type) {
		return builder.build(
				type,
				"aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
				"bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb",
				"cccccccc-cccc-cccc-cccc-cccccccccccc",
				"dddddddd-dddd-dddd-dddd-dddddddddddd");
	}

	private static void assertAmountScale(TradeBundle bundle) {
		for (var payment : bundle.getPayments()) {
			BigDecimal amount = payment.getAmount();
			assertTrue(amount.scale() <= 2);
			assertTrue(amount.compareTo(new BigDecimal("0.01")) >= 0);
			assertTrue(amount.compareTo(new BigDecimal("1000000.00")) <= 0);
		}
	}
}
