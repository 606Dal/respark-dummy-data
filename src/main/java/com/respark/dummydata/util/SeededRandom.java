package com.respark.dummydata.util;

import java.nio.charset.StandardCharsets;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Deterministic helpers bound to datasetId + seed.
 * UUID / idempotency / provider ids include datasetId so different datasets never collide.
 */
public final class SeededRandom {

	private final String datasetId;
	private final long seed;
	private final Random random;
	private final AtomicLong sequence = new AtomicLong(0L);

	public SeededRandom(String datasetId, long seed) {
		this.datasetId = DatasetIds.requireValid(datasetId);
		this.seed = seed;
		this.random = new Random(seed);
	}

	public String getDatasetId() {
		return datasetId;
	}

	public long getSeed() {
		return seed;
	}

	public Random getRandom() {
		return random;
	}

	public int nextInt(int bound) {
		if (bound <= 0) {
			throw new IllegalArgumentException("bound must be > 0");
		}
		return random.nextInt(bound);
	}

	public long nextLong() {
		return random.nextLong();
	}

	public double nextDouble() {
		return random.nextDouble();
	}

	public boolean nextBoolean(double probability) {
		return random.nextDouble() < probability;
	}

	public double nextGaussianLike() {
		return random.nextGaussian();
	}

	public long nextSequence() {
		return sequence.getAndIncrement();
	}

	public UUID nextUuid(String namespace) {
		long counter = nextSequence();
		String material = datasetId + ":" + seed + ":" + namespace + ":" + counter;
		return UUID.nameUUIDFromBytes(material.getBytes(StandardCharsets.UTF_8));
	}

	public String nextUuidString(String namespace) {
		return nextUuid(namespace).toString();
	}

	public String nextProviderSessionId() {
		return deterministicProviderId("cs");
	}

	public String nextProviderIntentId() {
		return deterministicProviderId("pi");
	}

	public String nextProviderChargeId() {
		return deterministicProviderId("ch");
	}

	public String nextProviderRefundId() {
		return deterministicProviderId("re");
	}

	public String nextIdempotencyKey(String prefix) {
		return prefix + "_" + nextUuidString("idem");
	}

	private String deterministicProviderId(String kind) {
		long counter = nextSequence();
		String material = datasetId + ":" + seed + ":provider:" + kind + ":" + counter;
		String hex = UUID.nameUUIDFromBytes(material.getBytes(StandardCharsets.UTF_8)).toString().replace("-", "");
		return kind + "_dummy_" + hex;
	}
}
