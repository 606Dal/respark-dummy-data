package com.respark.dummydata.config;

import java.util.Locale;

public enum DistributionMode {
	UNIFORM,
	BIASED;

	public static DistributionMode from(String raw) {
		if (raw == null || raw.isBlank()) {
			return UNIFORM;
		}
		return DistributionMode.valueOf(raw.trim().toUpperCase(Locale.ROOT));
	}
}
