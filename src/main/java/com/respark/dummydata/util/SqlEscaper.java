package com.respark.dummydata.util;

public final class SqlEscaper {

	private SqlEscaper() {
	}

	public static String quoteNullable(String value) {
		if (value == null) {
			return "NULL";
		}
		return "'" + escape(value) + "'";
	}

	public static String quote(String value) {
		if (value == null) {
			throw new IllegalArgumentException("value must not be null");
		}
		return "'" + escape(value) + "'";
	}

	public static String escape(String value) {
		StringBuilder builder = new StringBuilder(value.length() + 8);
		for (int i = 0; i < value.length(); i++) {
			char ch = value.charAt(i);
			switch (ch) {
				case '\0' -> builder.append("\\0");
				case '\n' -> builder.append("\\n");
				case '\r' -> builder.append("\\r");
				case '\t' -> builder.append("\\t");
				case '\b' -> builder.append("\\b");
				case '\u001a' -> builder.append("\\Z");
				case '\\' -> builder.append("\\\\");
				case '\'' -> builder.append("\\'");
				case '"' -> builder.append("\\\"");
				default -> builder.append(ch);
			}
		}
		return builder.toString();
	}
}
