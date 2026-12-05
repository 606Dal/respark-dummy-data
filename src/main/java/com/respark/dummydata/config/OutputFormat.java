package com.respark.dummydata.config;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

public enum OutputFormat {
	SQL,
	CSV;

	public static Set<OutputFormat> parse(String raw) {
		EnumSet<OutputFormat> formats = EnumSet.noneOf(OutputFormat.class);
		if (raw == null || raw.isBlank()) {
			formats.add(SQL);
			formats.add(CSV);
			return formats;
		}
		for (String token : raw.split(",")) {
			String value = token.trim().toUpperCase(Locale.ROOT);
			if (value.isEmpty()) {
				continue;
			}
			formats.add(OutputFormat.valueOf(value));
		}
		if (formats.isEmpty()) {
			formats.add(SQL);
			formats.add(CSV);
		}
		return formats;
	}
}
