package com.respark.dummydata.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class DatasetIdsTest {

	@Test
	void acceptsSafeIds() {
		assertEquals("demo-01", DatasetIds.requireValid("demo-01"));
		assertEquals("ds_seed42.small", DatasetIds.requireValid("ds_seed42.small"));
	}

	@Test
	void rejectsPathTraversalAndSeparators() {
		assertThrows(IllegalArgumentException.class, () -> DatasetIds.requireValid("../secret"));
		assertThrows(IllegalArgumentException.class, () -> DatasetIds.requireValid("a/b"));
		assertThrows(IllegalArgumentException.class, () -> DatasetIds.requireValid("a\\b"));
		assertThrows(IllegalArgumentException.class, () -> DatasetIds.requireValid(""));
	}

	@Test
	void assertUnderOutputRejectsEscape() {
		Path root = Path.of("dummy-data", "output").toAbsolutePath().normalize();
		assertThrows(
				IllegalArgumentException.class,
				() -> DatasetIds.assertUnderOutput(root, root.getParent().resolve("other")));
	}
}
