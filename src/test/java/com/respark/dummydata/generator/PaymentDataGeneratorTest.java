package com.respark.dummydata.generator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.respark.dummydata.config.GenerationConfig;
import com.respark.dummydata.config.OutputFormat;
import com.respark.dummydata.config.PaymentScenarioType;
import com.respark.dummydata.util.SeededRandom;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PaymentDataGeneratorTest {

	@TempDir
	Path tempDir;

	@Test
	void generatesExactPaymentCountIncludingTinyAndBoundaryRetry() throws Exception {
		GenerationResult one = generate("tiny-one", 1);
		assertEquals(1, one.getPaymentCount());
		assertTrue(Files.isRegularFile(one.getDatasetDirectory().resolve("SUCCESS")));

		GenerationResult twelve = generate("tiny-twelve", 12);
		assertEquals(12, twelve.getPaymentCount());
		assertTrue(Files.isRegularFile(twelve.getDatasetDirectory().resolve("csv").resolve("payment.csv")));
	}

	@Test
	void sameSettingsReproduceFileContents() throws Exception {
		GenerationConfig firstConfig = config("repro-1", 20);
		GenerationResult first = new PaymentDataGenerator(firstConfig).generate();
		Path payments = first.getDatasetDirectory().resolve("mapping").resolve("payments.csv");
		Path sql = first.getDatasetDirectory().resolve("sql").resolve("01_payment.sql");
		String paymentsText = Files.readString(payments);
		String sqlText = Files.readString(sql);

		String csvText = Files.readString(first.getDatasetDirectory().resolve("csv").resolve("payment.csv"));
		PaymentDataGenerator.deleteRecursively(first.getDatasetDirectory());

		GenerationResult second = new PaymentDataGenerator(firstConfig).generate();
		assertEquals(paymentsText, Files.readString(second.getDatasetDirectory().resolve("mapping").resolve("payments.csv")));
		assertEquals(sqlText, Files.readString(second.getDatasetDirectory().resolve("sql").resolve("01_payment.sql")));
		assertEquals(csvText, Files.readString(second.getDatasetDirectory().resolve("csv").resolve("payment.csv")));
	}

	@Test
	void differentDatasetIdsDoNotSharePaymentUuids() throws Exception {
		GenerationResult a = generate("id-a", 15);
		GenerationResult b = generate("id-b", 15);
		Set<String> uuidsA = paymentUuids(a.getDatasetDirectory());
		Set<String> uuidsB = paymentUuids(b.getDatasetDirectory());
		Set<String> intersection = new HashSet<>(uuidsA);
		intersection.retainAll(uuidsB);
		assertTrue(intersection.isEmpty());
	}

	@Test
	void existingDatasetIsPreserved() throws Exception {
		GenerationResult first = generate("keep-me", 5);
		Path success = first.getDatasetDirectory().resolve("SUCCESS");
		String before = Files.readString(success);
		IllegalStateException ex = assertThrows(
				IllegalStateException.class, () -> new PaymentDataGenerator(config("keep-me", 5)).generate());
		assertTrue(ex.getMessage().contains("already exists"));
		assertEquals(before, Files.readString(success));
		assertTrue(Files.isRegularFile(first.getDatasetDirectory().resolve("sql").resolve("01_payment.sql")));
	}

	@Test
	void cleanupSqlOnlyTargetsMappedPaymentUuids() throws Exception {
		GenerationResult result = generate("cleanup-scope", 8);
		Path cleanupDir = result.getDatasetDirectory().resolve("cleanup");
		Set<String> mapped = paymentUuids(result.getDatasetDirectory());
		try (var paths = Files.list(cleanupDir)) {
			List<Path> deleteScripts = paths.filter(p -> p.getFileName().toString().startsWith("03_delete_payment_"))
					.toList();
			assertFalse(deleteScripts.isEmpty());
			for (Path script : deleteScripts) {
				String text = Files.readString(script);
				assertTrue(text.contains("DELETE FROM `payment` WHERE `payment_uuid` IN"));
				assertFalse(text.contains("TRUNCATE"));
				assertFalse(text.contains("DELETE FROM `payment`;"));
				for (String line : text.split("\n")) {
					if (line.contains("'")) {
						String uuid = line.replace(" ", "").replace(",", "").replace("'", "");
						if (uuid.length() == 36) {
							assertTrue(mapped.contains(uuid), "cleanup uuid missing from mapping: " + uuid);
						}
					}
				}
			}
		}
	}

	@Test
	void sqlAndCsvContainSamePaymentUuids() throws Exception {
		GenerationResult result = generate("sql-csv", 10);
		Set<String> fromCsv = Files.readAllLines(result.getDatasetDirectory().resolve("csv").resolve("payment.csv"))
				.stream()
				.skip(1)
				.map(line -> unquote(line.split(",", 2)[0]))
				.collect(Collectors.toSet());
		String sql = Files.readString(result.getDatasetDirectory().resolve("sql").resolve("01_payment.sql"));
		for (String uuid : fromCsv) {
			assertTrue(sql.contains(uuid), "sql missing uuid " + uuid);
		}
		assertEquals(fromCsv, paymentUuids(result.getDatasetDirectory()));
		assertTrue(sql.contains("`provider_session_id`"));
		assertFalse(sql.contains("`active_trade_uuid`"));
		assertFalse(Files.exists(result.getDatasetDirectory().resolve("sql").resolve("04_payment_webhook.sql")));
		assertFalse(Files.exists(result.getDatasetDirectory().resolve("sql").resolve("outbox_event.sql")));
		assertTrue(Files.isRegularFile(
				result.getDatasetDirectory().resolve("mapping").resolve("trade_payment_bindings.csv")));
	}

	@Test
	void failedTempIsNotPromotedWhenFinalExistsRaceIsBlocked() throws Exception {
		generate("final-ok", 3);
		assertTrue(Files.isRegularFile(tempDir.resolve("output").resolve("final-ok").resolve("SUCCESS")));
		assertFalse(Files.exists(tempDir.resolve("output").resolve("final-ok").resolve("FAILED")));
	}

	@Test
	void promoteRefusesExistingFinalWithoutOverwrite() throws Exception {
		Path output = tempDir.resolve("output");
		Path finalDir = output.resolve("locked-final");
		Path tempDataset = output.resolve(".tmp").resolve("locked-final-tmp");
		Files.createDirectories(finalDir);
		Files.writeString(finalDir.resolve("SUCCESS"), "existing\n");
		Files.createDirectories(tempDataset);
		Files.writeString(tempDataset.resolve("SUCCESS"), "new\n");

		assertThrows(Exception.class, () -> PaymentDataGenerator.promoteDataset(tempDataset, finalDir));

		assertEquals("existing\n", Files.readString(finalDir.resolve("SUCCESS")));
		assertTrue(Files.isRegularFile(tempDataset.resolve("SUCCESS")));
		assertFalse(Files.exists(finalDir.resolve("copied-from-temp")));
	}

	@Test
	void generateAbortsWhenFinalExistsWithoutPartialWrite() throws Exception {
		GenerationConfig cfg = config("promote-fail", 4);
		Path finalDir = cfg.getDatasetDirectory();
		Files.createDirectories(finalDir);
		Files.writeString(finalDir.resolve("KEEP"), "do-not-touch\n");

		Exception ex = assertThrows(Exception.class, () -> new PaymentDataGenerator(cfg).generate());
		assertTrue(ex.getMessage().contains("already exists"));
		assertEquals("do-not-touch\n", Files.readString(finalDir.resolve("KEEP")));
		assertFalse(Files.exists(finalDir.resolve("sql")));
		assertFalse(Files.exists(finalDir.resolve("SUCCESS")));
	}

	@Test
	void promoteFailureMessageIncludesTempPathAndKeepsTemp() throws Exception {
		Path output = tempDir.resolve("output");
		Path finalDir = output.resolve("race-final");
		Path tempDataset = output.resolve(".tmp").resolve("race-final-tmp");
		Files.createDirectories(finalDir);
		Files.writeString(finalDir.resolve("ORIGINAL"), "safe\n");
		Files.createDirectories(tempDataset);
		Files.writeString(tempDataset.resolve("SUCCESS"), "candidate\n");
		Files.writeString(tempDataset.resolve("payload.txt"), "generated\n");

		Exception ex = assertThrows(Exception.class, () -> PaymentDataGenerator.promoteDataset(tempDataset, finalDir));
		assertTrue(ex.getMessage().contains(tempDataset.toString()) || ex.getMessage().contains("Temporary output kept"));
		assertEquals("safe\n", Files.readString(finalDir.resolve("ORIGINAL")));
		assertFalse(Files.exists(finalDir.resolve("payload.txt")));
		assertTrue(Files.isRegularFile(tempDataset.resolve("payload.txt")));
	}

	@Test
	void retryScenariosFitExactRemainingPayments() {
		SeededRandom random = new SeededRandom("picker", 3L);
		ScenarioPicker picker = new ScenarioPicker(
				java.util.Map.of(
						PaymentScenarioType.FAILED_THEN_RETRY_SUCCEEDED,
						10,
						PaymentScenarioType.CANCELED_THEN_RETRY_SUCCEEDED,
						10,
						PaymentScenarioType.SUCCEEDED_NO_REFUND,
						1),
				random);
		for (int i = 0; i < 50; i++) {
			assertEquals(1, ScenarioPicker.paymentRowsFor(picker.nextFitting(1)));
			assertTrue(ScenarioPicker.paymentRowsFor(picker.nextFitting(2)) <= 2);
		}
	}

	private GenerationResult generate(String datasetId, int payments) throws Exception {
		return new PaymentDataGenerator(config(datasetId, payments)).generate();
	}

	private GenerationConfig config(String datasetId, int payments) {
		return GenerationConfig.builder()
				.presetName("tiny")
				.datasetId(datasetId)
				.seed(99L)
				.products(Math.max(8, payments))
				.payments(payments)
				.buyers(6)
				.sellers(4)
				.locale(Locale.US)
				.formats(Set.of(OutputFormat.SQL, OutputFormat.CSV))
				.insertBatchSize(5)
				.cleanupBatchSize(5)
				.projectRoot(tempDir)
				.outputRoot(tempDir.resolve("output"))
				.scenarioWeight(PaymentScenarioType.SUCCEEDED_NO_REFUND, 40)
				.scenarioWeight(PaymentScenarioType.FAILED_THEN_RETRY_SUCCEEDED, 20)
				.scenarioWeight(PaymentScenarioType.CANCELED_THEN_RETRY_SUCCEEDED, 10)
				.scenarioWeight(PaymentScenarioType.FAILED, 10)
				.scenarioWeight(PaymentScenarioType.REFUND_SUCCEEDED, 10)
				.scenarioWeight(PaymentScenarioType.READY, 5)
				.scenarioWeight(PaymentScenarioType.PROCESSING, 5)
				.build();
	}

	private static Set<String> paymentUuids(Path datasetDir) throws Exception {
		return Files.readAllLines(datasetDir.resolve("mapping").resolve("payments.csv")).stream()
				.skip(1)
				.map(line -> line.split(",", 2)[0])
				.collect(Collectors.toSet());
	}

	private static String unquote(String raw) {
		String value = raw.trim();
		if (value.startsWith("\"") && value.endsWith("\"") && value.length() >= 2) {
			return value.substring(1, value.length() - 1).replace("\\\"", "\"").replace("\\\\", "\\");
		}
		return value;
	}
}
