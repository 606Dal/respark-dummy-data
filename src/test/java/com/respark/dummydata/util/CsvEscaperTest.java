package com.respark.dummydata.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class CsvEscaperTest {

	@Test
	void alwaysQuotesAndEscapesSpecialCharacters() {
		assertEquals("\"plain\"", CsvEscaper.field("plain"));
		assertEquals("\"a,b\"", CsvEscaper.field("a,b"));
		assertEquals("\"a\\\"b\"", CsvEscaper.field("a\"b"));
		assertEquals("\"a\\\\b\"", CsvEscaper.field("a\\b"));
		assertEquals("\"a\\nb\"", CsvEscaper.field("a\nb"));
		assertEquals("\\N", CsvEscaper.nullable(null));
		assertEquals("\"x\"", CsvEscaper.nullable("x"));
	}
}
