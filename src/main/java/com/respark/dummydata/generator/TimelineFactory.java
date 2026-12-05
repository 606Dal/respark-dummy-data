package com.respark.dummydata.generator;

import com.respark.dummydata.config.DistributionMode;
import com.respark.dummydata.config.GenerationConfig;
import com.respark.dummydata.util.SeededRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

public final class TimelineFactory {

	private final Instant reference;
	private final long windowSeconds;
	private final SeededRandom random;
	private final DistributionMode distributionMode;
	private final Instant hotspotCenter;

	public TimelineFactory(GenerationConfig config, SeededRandom random) {
		this.reference = config.getReferenceInstant();
		this.windowSeconds = Duration.ofDays(30L * config.getPeriodMonths()).getSeconds();
		this.random = random;
		this.distributionMode = config.getDistributionMode();
		this.hotspotCenter = reference.minus(Duration.ofDays(14));
	}

	public Instant tradeCreatedAt() {
		if (distributionMode == DistributionMode.BIASED && random.nextBoolean(0.35)) {
			long offset = (long) (random.nextGaussianLike() * Duration.ofDays(3).getSeconds());
			Instant candidate = hotspotCenter.plusSeconds(offset);
			if (candidate.isAfter(reference)) {
				return reference.minusSeconds(60);
			}
			Instant start = reference.minusSeconds(windowSeconds);
			if (candidate.isBefore(start)) {
				return start.plusSeconds(60);
			}
			return candidate.truncatedTo(ChronoUnit.MILLIS);
		}
		long offset = Math.floorMod(random.nextLong(), Math.max(1L, windowSeconds));
		return reference.minusSeconds(offset).truncatedTo(ChronoUnit.MILLIS);
	}

	public Instant plusMinutes(Instant base, int minInclusive, int maxInclusive) {
		int span = Math.max(0, maxInclusive - minInclusive);
		int minutes = minInclusive + (span == 0 ? 0 : random.nextInt(span + 1));
		return base.plus(Duration.ofMinutes(minutes)).truncatedTo(ChronoUnit.MILLIS);
	}
}
