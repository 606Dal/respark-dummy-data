package com.respark.dummydata.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CliArgumentsTest {

	@TempDir
	Path tempDir;

	@Test
	void rejectsInvalidDatasetIdAndPayments() throws Exception {
		Path presets = tempDir.resolve("config").resolve("presets");
		Files.createDirectories(presets);
		Files.writeString(
				presets.resolve("small.properties"),
				"""
				products=10
				payments=10
				buyers=5
				sellers=3
				weight.succeededNoRefund=1
				period.months=6
				distribution=uniform
				format=sql,csv
				insert.batchSize=10
				cleanup.batchSize=10
				locale=en-US
				""");

		IllegalArgumentException badId = assertThrows(
				IllegalArgumentException.class,
				() -> CliArguments.parse(new String[] {"--preset", "small", "--dataset-id", "../x"}, tempDir));
		assertTrue(badId.getMessage().contains("datasetId"));

		IllegalArgumentException badPayments = assertThrows(
				IllegalArgumentException.class,
				() -> CliArguments.parse(new String[] {"--preset", "small", "--payments", "0"}, tempDir));
		assertTrue(badPayments.getMessage().contains("--payments"));
	}

	@Test
	void parsesValidOverrides() throws Exception {
		Path presets = tempDir.resolve("config").resolve("presets");
		Files.createDirectories(presets);
		Files.writeString(
				presets.resolve("custom.properties"),
				"""
				products=10
				payments=10
				buyers=5
				sellers=3
				weight.succeededNoRefund=1
				period.months=6
				distribution=uniform
				format=sql,csv
				insert.batchSize=10
				cleanup.batchSize=10
				locale=en-US
				""");

		GenerationConfig config = CliArguments.parse(
				new String[] {
					"--preset", "custom",
					"--products", "8",
					"--payments", "9",
					"--seed", "11",
					"--dataset-id", "cli-ok"
				},
				tempDir);
		assertEquals(8, config.getProducts());
		assertEquals(9, config.getPayments());
		assertEquals(11L, config.getSeed());
		assertEquals("cli-ok", config.getDatasetId());
	}
}
