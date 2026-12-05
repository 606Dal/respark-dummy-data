package com.respark.dummydata.generator;

import com.respark.dummydata.config.DistributionMode;
import com.respark.dummydata.config.GenerationConfig;
import com.respark.dummydata.util.SeededRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Logical UUID pools for payment-only testing. These are not real member/product
 * service rows and must not be treated as cross-service integration fixtures.
 */
public final class UuidPool {

	private final List<String> buyers;
	private final List<String> sellers;
	private final List<String> products;
	private final SeededRandom random;
	private final DistributionMode distributionMode;
	private final int[] buyerWeights;
	private final int[] productWeights;
	private final int buyerWeightTotal;
	private final int productWeightTotal;

	public UuidPool(GenerationConfig config, SeededRandom random) {
		this.random = random;
		this.distributionMode = config.getDistributionMode();
		this.buyers = new ArrayList<>(config.getBuyers());
		this.sellers = new ArrayList<>(config.getSellers());
		this.products = new ArrayList<>(config.getProducts());

		for (int i = 0; i < config.getBuyers(); i++) {
			buyers.add(random.nextUuidString("buyer"));
		}
		for (int i = 0; i < config.getSellers(); i++) {
			sellers.add(random.nextUuidString("seller"));
		}
		for (int i = 0; i < config.getProducts(); i++) {
			products.add(random.nextUuidString("product"));
		}

		this.buyerWeights = buildWeights(buyers.size());
		this.productWeights = buildWeights(products.size());
		this.buyerWeightTotal = sum(buyerWeights);
		this.productWeightTotal = sum(productWeights);
	}

	public List<String> getBuyers() {
		return Collections.unmodifiableList(buyers);
	}

	public List<String> getSellers() {
		return Collections.unmodifiableList(sellers);
	}

	public List<String> getProducts() {
		return Collections.unmodifiableList(products);
	}

	public String pickBuyer() {
		return pick(buyers, buyerWeights, buyerWeightTotal);
	}

	public String pickSellerDifferentFrom(String buyerUuid) {
		String seller;
		int guard = 0;
		do {
			seller = sellers.get(random.nextInt(sellers.size()));
			guard++;
		} while (seller.equals(buyerUuid) && sellers.size() > 1 && guard < 20);
		if (seller.equals(buyerUuid) && sellers.size() == 1 && buyers.size() > 1) {
			// fallback: use another buyer as logical seller identity
			do {
				seller = buyers.get(random.nextInt(buyers.size()));
			} while (seller.equals(buyerUuid));
		}
		return seller;
	}

	public String pickProduct() {
		return pick(products, productWeights, productWeightTotal);
	}

	private String pick(List<String> values, int[] weights, int total) {
		if (distributionMode == DistributionMode.UNIFORM || total <= 0) {
			return values.get(random.nextInt(values.size()));
		}
		int ticket = random.nextInt(total);
		int running = 0;
		for (int i = 0; i < values.size(); i++) {
			running += weights[i];
			if (ticket < running) {
				return values.get(i);
			}
		}
		return values.get(values.size() - 1);
	}

	private int[] buildWeights(int size) {
		int[] weights = new int[size];
		if (distributionMode == DistributionMode.UNIFORM) {
			for (int i = 0; i < size; i++) {
				weights[i] = 1;
			}
			return weights;
		}
		// biased: first 10% of ids get higher weight for hotspot testing
		int hotspot = Math.max(1, size / 10);
		for (int i = 0; i < size; i++) {
			weights[i] = i < hotspot ? 10 : 1;
		}
		return weights;
	}

	private static int sum(int[] values) {
		int total = 0;
		for (int value : values) {
			total += value;
		}
		return total;
	}
}
