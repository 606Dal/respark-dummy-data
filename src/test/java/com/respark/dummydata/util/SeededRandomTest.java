package com.respark.dummydata.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class SeededRandomTest {

	@Test
	void sameDatasetAndSeedReproduceUuidSequence() {
		SeededRandom first = new SeededRandom("ds-a", 42L);
		SeededRandom second = new SeededRandom("ds-a", 42L);
		assertEquals(first.nextUuidString("payment"), second.nextUuidString("payment"));
		assertEquals(first.nextIdempotencyKey("pay"), second.nextIdempotencyKey("pay"));
		assertEquals(first.nextProviderIntentId(), second.nextProviderIntentId());
	}

	@Test
	void differentDatasetIdsDoNotCollideWithSameSeed() {
		SeededRandom first = new SeededRandom("ds-a", 42L);
		SeededRandom second = new SeededRandom("ds-b", 42L);
		assertNotEquals(first.nextUuidString("payment"), second.nextUuidString("payment"));
		assertNotEquals(first.nextProviderIntentId(), second.nextProviderIntentId());
	}

	@Test
	void providerIdsAreDeterministicAndPrefixed() {
		SeededRandom random = new SeededRandom("ds-a", 1L);
		String intent = random.nextProviderIntentId();
		assertTrue(intent.startsWith("pi_dummy_"));
		assertEquals(intent, new SeededRandom("ds-a", 1L).nextProviderIntentId());
	}
}
