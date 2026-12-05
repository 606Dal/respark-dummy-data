package com.respark.dummydata.util;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

public final class InstantFormat {

	private static final DateTimeFormatter MYSQL_DATETIME6 =
			DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSSSSS").withZone(ZoneOffset.UTC);

	private InstantFormat() {
	}

	public static String toMysql(Instant instant) {
		if (instant == null) {
			return null;
		}
		return MYSQL_DATETIME6.format(instant);
	}

	public static String sqlLiteral(Instant instant) {
		if (instant == null) {
			return "NULL";
		}
		return SqlEscaper.quote(toMysql(instant));
	}
}
