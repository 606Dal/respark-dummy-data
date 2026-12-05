package com.respark.dummydata.generator;

import com.respark.dummydata.config.PaymentScenarioType;
import com.respark.dummydata.util.SeededRandom;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class ScenarioPicker {

	private final List<PaymentScenarioType> wheel = new ArrayList<>();
	private final List<PaymentScenarioType> singleRowWheel = new ArrayList<>();
	private final SeededRandom random;

	public ScenarioPicker(Map<PaymentScenarioType, Integer> weights, SeededRandom random) {
		this.random = random;
		Map<PaymentScenarioType, Integer> safe = new EnumMap<>(PaymentScenarioType.class);
		safe.putAll(weights);
		for (PaymentScenarioType type : PaymentScenarioType.values()) {
			int weight = safe.getOrDefault(type, 0);
			for (int i = 0; i < weight; i++) {
				wheel.add(type);
				if (paymentRowsFor(type) == 1) {
					singleRowWheel.add(type);
				}
			}
		}
		if (wheel.isEmpty()) {
			wheel.add(PaymentScenarioType.SUCCEEDED_NO_REFUND);
		}
		if (singleRowWheel.isEmpty()) {
			singleRowWheel.add(PaymentScenarioType.SUCCEEDED_NO_REFUND);
		}
	}

	public PaymentScenarioType nextFitting(int remainingPayments) {
		if (remainingPayments <= 0) {
			throw new IllegalArgumentException("remainingPayments must be > 0");
		}
		if (remainingPayments == 1) {
			return singleRowWheel.get(random.nextInt(singleRowWheel.size()));
		}
		PaymentScenarioType candidate = wheel.get(random.nextInt(wheel.size()));
		if (paymentRowsFor(candidate) > remainingPayments) {
			return singleRowWheel.get(random.nextInt(singleRowWheel.size()));
		}
		return candidate;
	}

	public static int paymentRowsFor(PaymentScenarioType type) {
		return switch (type) {
			case FAILED_THEN_RETRY_SUCCEEDED, CANCELED_THEN_RETRY_SUCCEEDED -> 2;
			default -> 1;
		};
	}
}
