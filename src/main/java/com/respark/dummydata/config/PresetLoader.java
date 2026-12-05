package com.respark.dummydata.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

public final class PresetLoader {

	private PresetLoader() {
	}

	public static Properties load(Path projectRoot, String presetName) throws IOException {
		Path file = projectRoot.resolve("config").resolve("presets").resolve(presetName + ".properties");
		if (Files.isRegularFile(file)) {
			try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				Properties properties = new Properties();
				properties.load(reader);
				return properties;
			}
		}

		String classpath = "/presets/" + presetName + ".properties";
		try (InputStream in = PresetLoader.class.getResourceAsStream(classpath)) {
			if (in == null) {
				throw new IOException("Preset not found: " + presetName + " (" + file + ")");
			}
			Properties properties = new Properties();
			properties.load(in);
			return properties;
		}
	}

	public static void apply(Properties properties, GenerationConfig.Builder builder) {
		int products = intValue(properties, "products", 100);
		int payments = intValue(properties, "payments", products);

		builder.products(products);
		builder.payments(payments);
		builder.buyers(intValue(properties, "buyers", Math.max(2, products / 2)));
		builder.sellers(intValue(properties, "sellers", Math.max(1, products / 3)));
		builder.periodMonths(intValue(properties, "period.months", 6));
		builder.distributionMode(DistributionMode.from(properties.getProperty("distribution", "uniform")));
		builder.formats(OutputFormat.parse(properties.getProperty("format", "sql,csv")));
		builder.insertBatchSize(intValue(properties, "insert.batchSize", 100));
		builder.cleanupBatchSize(intValue(properties, "cleanup.batchSize", 200));

		String localeTag = properties.getProperty("locale", "en-US");
		builder.locale(Locale.forLanguageTag(localeTag));

		builder.scenarioWeight(PaymentScenarioType.READY, intValue(properties, "weight.ready", 5));
		builder.scenarioWeight(PaymentScenarioType.PROCESSING, intValue(properties, "weight.processing", 5));
		builder.scenarioWeight(
				PaymentScenarioType.SUCCEEDED_NO_REFUND, intValue(properties, "weight.succeededNoRefund", 40));
		builder.scenarioWeight(PaymentScenarioType.FAILED, intValue(properties, "weight.failed", 12));
		builder.scenarioWeight(PaymentScenarioType.CANCELED, intValue(properties, "weight.canceled", 8));
		builder.scenarioWeight(
				PaymentScenarioType.FAILED_THEN_RETRY_SUCCEEDED,
				intValue(properties, "weight.failedThenRetrySucceeded", 8));
		builder.scenarioWeight(
				PaymentScenarioType.CANCELED_THEN_RETRY_SUCCEEDED,
				intValue(properties, "weight.canceledThenRetrySucceeded", 2));
		builder.scenarioWeight(PaymentScenarioType.REFUND_READY, intValue(properties, "weight.refundReady", 4));
		builder.scenarioWeight(
				PaymentScenarioType.REFUND_PROCESSING, intValue(properties, "weight.refundProcessing", 3));
		builder.scenarioWeight(PaymentScenarioType.REFUND_FAILED, intValue(properties, "weight.refundFailed", 3));
		builder.scenarioWeight(
				PaymentScenarioType.REFUND_SUCCEEDED, intValue(properties, "weight.refundSucceeded", 6));
		builder.scenarioWeight(
				PaymentScenarioType.REFUND_FAILED_THEN_RETRY, intValue(properties, "weight.refundFailedThenRetry", 2));
		builder.scenarioWeight(
				PaymentScenarioType.REFUND_FAILED_THEN_RETRY_SUCCEEDED,
				intValue(properties, "weight.refundFailedThenRetrySucceeded", 2));
	}

	private static int intValue(Properties properties, String key, int defaultValue) {
		String raw = properties.getProperty(key);
		if (raw == null || raw.isBlank()) {
			return defaultValue;
		}
		return Integer.parseInt(raw.trim());
	}
}
