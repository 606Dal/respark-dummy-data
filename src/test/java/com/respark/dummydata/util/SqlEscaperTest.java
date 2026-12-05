package com.respark.dummydata.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SqlEscaperTest {

	@Test
	void escapesQuotesAndNull() {
		assertEquals("NULL", SqlEscaper.quoteNullable(null));
		assertEquals("'O\\'Brien'", SqlEscaper.quote("O'Brien"));
		assertEquals("'a\\\\b'", SqlEscaper.quote("a\\b"));
	}
}
