package com.respark.dummydata.util;

/**
 * CSV formatting aligned with MySQL LOAD DATA:
 * FIELDS TERMINATED BY ',' OPTIONALLY ENCLOSED BY '"' ESCAPED BY '\\\\'
 * NULL marker is unquoted \N.
 */
public final class CsvEscaper {

	private CsvEscaper() {
	}

	public static String field(String value) {
		if (value == null) {
			throw new IllegalArgumentException("use nullable() for null fields");
		}
		String escaped = escape(value);
		return '"' + escaped + '"';
	}

	public static String nullable(String value) {
		if (value == null) {
			return "\\N";
		}
		return field(value);
	}

	public static String escape(String value) {
		StringBuilder builder = new StringBuilder(value.length() + 8);
		for (int i = 0; i < value.length(); i++) {
			char ch = value.charAt(i);
			switch (ch) {
				case '\\' -> builder.append("\\\\");
				case '"' -> builder.append("\\\"");
				case '\n' -> builder.append("\\n");
				case '\r' -> builder.append("\\r");
				case '\t' -> builder.append("\\t");
				case '\0' -> builder.append("\\0");
				default -> builder.append(ch);
			}
		}
		return builder.toString();
	}
}
