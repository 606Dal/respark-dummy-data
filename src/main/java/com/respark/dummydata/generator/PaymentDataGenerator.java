package com.respark.dummydata.generator;

import com.respark.dummydata.config.GenerationConfig;
import com.respark.dummydata.config.OutputFormat;
import com.respark.dummydata.config.PaymentScenarioType;
import com.respark.dummydata.util.DatasetIds;
import com.respark.dummydata.util.SeededRandom;
import com.respark.dummydata.validator.ConsistencyValidator;
import com.respark.dummydata.writer.PaymentWriters;
import java.io.IOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.LinkedHashMap;
import java.util.Map;
import net.datafaker.Faker;
import net.datafaker.service.RandomService;

public final class PaymentDataGenerator {

	private final GenerationConfig config;

	public PaymentDataGenerator(GenerationConfig config) {
		this.config = config;
	}

	public GenerationResult generate() throws IOException {
		long started = System.currentTimeMillis();
		Path outputRoot = config.getOutputRoot();
		Path finalDir = config.getDatasetDirectory();
		DatasetIds.requireValid(config.getDatasetId());
		DatasetIds.assertUnderOutput(outputRoot, finalDir);

		if (Files.exists(finalDir)) {
			throw new IllegalStateException(
					"Dataset directory already exists and will not be overwritten: " + finalDir);
		}

		Files.createDirectories(outputRoot);
		Path tmpRoot = outputRoot.resolve(".tmp");
		Files.createDirectories(tmpRoot);
		DatasetIds.assertUnderOutput(outputRoot, tmpRoot);

		Path tempDir = Files.createTempDirectory(tmpRoot, config.getDatasetId() + "-");
		DatasetIds.assertUnderOutput(outputRoot, tempDir);

		boolean success = false;
		try {
			GenerationResult result = generateInto(tempDir, started);
			Path parent = finalDir.getParent();
			if (parent != null) {
				Files.createDirectories(parent);
			}
			promoteDataset(tempDir, finalDir);
			success = true;
			return new GenerationResult(
					finalDir,
					result.getPaymentCount(),
					result.getStatusLogCount(),
					result.getRefundCount(),
					result.getTradeCount(),
					result.getBuyerCount(),
					result.getProductCount(),
					result.getScenarioCounts(),
					System.currentTimeMillis() - started);
		} catch (Exception ex) {
			throw enrichFailure(ex, tempDir, finalDir);
		} finally {
			if (!success) {
				writeFailureMarker(tempDir);
			}
		}
	}

	private GenerationResult generateInto(Path datasetDir, long started) throws IOException {
		Path sqlDir = datasetDir.resolve("sql");
		Path csvDir = datasetDir.resolve("csv");
		Path mappingDir = datasetDir.resolve("mapping");
		Path cleanupDir = datasetDir.resolve("cleanup");
		Files.createDirectories(sqlDir);
		Files.createDirectories(csvDir);

		SeededRandom random = new SeededRandom(config.getDatasetId(), config.getSeed());
		Faker faker = new Faker(config.getLocale(), new RandomService(random.getRandom()));
		UuidPool pool = new UuidPool(config, random);
		TimelineFactory timeline = new TimelineFactory(config, random);
		PaymentScenarioBuilder builder = new PaymentScenarioBuilder(random, faker, timeline);
		ScenarioPicker picker = new ScenarioPicker(config.getScenarioWeights(), random);

		boolean writeSql = config.getFormats().contains(OutputFormat.SQL);
		boolean writeCsv = config.getFormats().contains(OutputFormat.CSV);

		Map<String, Long> scenarioCounts = new LinkedHashMap<>();
		for (PaymentScenarioType type : PaymentScenarioType.values()) {
			scenarioCounts.put(type.name(), 0L);
		}

		long tradeCount = 0L;
		long paymentCount = 0L;

		try (PaymentWriters writers =
						PaymentWriters.create(sqlDir, csvDir, config.getInsertBatchSize(), writeSql, writeCsv);
				MappingAndCleanupWriter mapping =
						new MappingAndCleanupWriter(mappingDir, cleanupDir, config.getCleanupBatchSize())) {

			for (String buyer : pool.getBuyers()) {
				mapping.writeBuyer(buyer);
			}
			for (String seller : pool.getSellers()) {
				mapping.writeSeller(seller);
			}
			for (String product : pool.getProducts()) {
				mapping.writeProduct(product);
			}

			while (paymentCount < config.getPayments()) {
				int remaining = config.getPayments() - (int) paymentCount;
				PaymentScenarioType scenario = picker.nextFitting(remaining);
				int projected = ScenarioPicker.paymentRowsFor(scenario);
				if (projected > remaining) {
					throw new IllegalStateException(
							"Scenario " + scenario + " needs " + projected + " payments but remaining=" + remaining);
				}

				String buyer = pool.pickBuyer();
				String seller = pool.pickSellerDifferentFrom(buyer);
				String product = pool.pickProduct();
				String tradeUuid = random.nextUuidString("trade");

				var bundle = builder.build(scenario, tradeUuid, buyer, seller, product);
				if (bundle.getPayments().size() != projected) {
					throw new IllegalStateException(
							"Scenario " + scenario + " produced " + bundle.getPayments().size()
									+ " payments, expected " + projected);
				}
				ConsistencyValidator.validateBundle(bundle);

				mapping.writeTrade(
						bundle.getTradeUuid(),
						bundle.getBuyerUuid(),
						bundle.getSellerUuid(),
						bundle.getProductUuid(),
						bundle.getScenarioType().name());

				var bound = selectBoundPayment(bundle.getPayments());
				mapping.writeTradePaymentBinding(
						bundle.getTradeUuid(),
						bound.getPaymentUuid(),
						bound.getStatus().name(),
						bound.getAmount().toPlainString());

				for (var payment : bundle.getPayments()) {
					writers.writePayment(payment);
					mapping.writePayment(payment.getPaymentUuid(), payment.getTradeUuid(), payment.getStatus().name());
				}
				for (var log : bundle.getStatusLogs()) {
					writers.writeStatusLog(log);
				}
				for (var refund : bundle.getRefunds()) {
					writers.writeRefund(refund);
					mapping.writeRefund(refund.getRefundUuid(), refund.getPaymentUuid(), refund.getStatus().name());
				}

				paymentCount += bundle.getPayments().size();
				tradeCount++;
				scenarioCounts.merge(scenario.name(), 1L, Long::sum);

				if (tradeCount % 1000 == 0) {
					System.out.printf(
							"progress trades=%d payments=%d/%d%n",
							tradeCount, paymentCount, config.getPayments());
				}
			}

			if (paymentCount != config.getPayments()) {
				throw new IllegalStateException(
						"Payment count mismatch: expected " + config.getPayments() + " but generated " + paymentCount);
			}
			if (writers.paymentCount() != config.getPayments()) {
				throw new IllegalStateException(
						"Writer payment count mismatch: expected "
								+ config.getPayments()
								+ " but wrote "
								+ writers.paymentCount());
			}

			GenerationResult result = new GenerationResult(
					datasetDir,
					writers.paymentCount(),
					writers.statusLogCount(),
					writers.refundCount(),
					tradeCount,
					pool.getBuyers().size(),
					pool.getProducts().size(),
					scenarioCounts,
					System.currentTimeMillis() - started);

			ManifestWriter.write(datasetDir, config, result, mappingDir, cleanupDir);
			Files.writeString(datasetDir.resolve("SUCCESS"), "ok\n");
			return result;
		}
	}

	static com.respark.dummydata.model.PaymentRecord selectBoundPayment(
			java.util.List<com.respark.dummydata.model.PaymentRecord> payments) {
		com.respark.dummydata.model.PaymentRecord blocking = null;
		for (var payment : payments) {
			switch (payment.getStatus()) {
				case READY, PROCESSING, SUCCEEDED, REFUNDED -> blocking = payment;
				default -> {
				}
			}
		}
		if (blocking != null) {
			return blocking;
		}
		return payments.get(payments.size() - 1);
	}

	/**
	 * Atomically renames tempDir to finalDir. Never copies with overwrite.
	 * If finalDir already exists or rename fails, tempDir is left intact and no partial final dataset is created.
	 */
	static void promoteDataset(Path tempDir, Path finalDir) throws IOException {
		if (Files.exists(finalDir)) {
			throw new FileAlreadyExistsException(
					finalDir.toString(),
					null,
					"Dataset directory already exists and will not be overwritten. Temporary output kept at: "
							+ tempDir);
		}
		try {
			Files.move(tempDir, finalDir);
		} catch (IOException ex) {
			throw new IOException(
					"Failed to promote temporary dataset by atomic rename. "
							+ "No copy-fallback is used, so the final directory was not partially written. "
							+ "finalDir="
							+ finalDir
							+ ", tempDir="
							+ tempDir
							+ ". Inspect the temporary directory and retry with a new dataset-id if needed. Cause: "
							+ ex.getMessage(),
					ex);
		}
		if (!Files.isDirectory(finalDir) || Files.exists(tempDir)) {
			throw new IOException(
					"Promote did not complete cleanly. finalDir=" + finalDir + ", tempDir=" + tempDir);
		}
	}

	private static IOException enrichFailure(Exception ex, Path tempDir, Path finalDir) {
		String message = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
		if (message.contains(tempDir.toString()) || message.contains("Temporary output kept")) {
			return ex instanceof IOException io ? io : new IOException(message, ex);
		}
		return new IOException(
				message
						+ " Temporary output kept at: "
						+ tempDir
						+ " (finalDir was not overwritten: "
						+ finalDir
						+ ")",
				ex);
	}

	private static void writeFailureMarker(Path tempDir) {
		try {
			if (Files.isDirectory(tempDir)) {
				Files.deleteIfExists(tempDir.resolve("SUCCESS"));
				Files.writeString(tempDir.resolve("FAILED"), "generation-or-promote-failed\n");
			}
		} catch (IOException ignored) {
			// best effort
		}
	}

	static void deleteRecursively(Path root) throws IOException {
		if (!Files.exists(root)) {
			return;
		}
		Files.walkFileTree(root, new SimpleFileVisitor<>() {
			@Override
			public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
				Files.delete(file);
				return FileVisitResult.CONTINUE;
			}

			@Override
			public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
				Files.delete(dir);
				return FileVisitResult.CONTINUE;
			}
		});
	}
}
