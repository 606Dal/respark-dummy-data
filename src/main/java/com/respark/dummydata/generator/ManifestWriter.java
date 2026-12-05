package com.respark.dummydata.generator;

import com.respark.dummydata.config.GenerationConfig;
import com.respark.dummydata.config.OutputFormat;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Map;

public final class ManifestWriter {

	private ManifestWriter() {
	}

	public static void write(
			Path datasetDir,
			GenerationConfig config,
			GenerationResult result,
			Path mappingDir,
			Path cleanupDir) throws IOException {
		Path manifest = datasetDir.resolve("manifest.properties");
		try (BufferedWriter writer = Files.newBufferedWriter(manifest, StandardCharsets.UTF_8)) {
			writer.write("# ReSpark dummy-data manifest\n");
			writer.write("datasetId=" + config.getDatasetId() + "\n");
			writer.write("preset=" + config.getPresetName() + "\n");
			writer.write("seed=" + config.getSeed() + "\n");
			writer.write("locale=" + config.getLocale().toLanguageTag() + "\n");
			writer.write("referenceInstant=" + config.getReferenceInstant() + "\n");
			writer.write("periodMonths=" + config.getPeriodMonths() + "\n");
			writer.write("distribution=" + config.getDistributionMode() + "\n");
			writer.write("logicalUuidOnly=" + config.isLogicalUuidOnly() + "\n");
			writer.write("uuidPurpose=payment-service-standalone-test\n");
			writer.write("notForCrossServiceIntegration=true\n");
			writer.write("products=" + config.getProducts() + "\n");
			writer.write("paymentsTarget=" + config.getPayments() + "\n");
			writer.write("paymentsGenerated=" + result.getPaymentCount() + "\n");
			writer.write("statusLogsGenerated=" + result.getStatusLogCount() + "\n");
			writer.write("refundsGenerated=" + result.getRefundCount() + "\n");
			writer.write("tradesGenerated=" + result.getTradeCount() + "\n");
			writer.write("formats=" + config.getFormats() + "\n");
			writer.write("mappingDir=" + mappingDir + "\n");
			writer.write("cleanupDir=" + cleanupDir + "\n");
			writer.write("# generatedAt is wall-clock metadata only; not part of data reproducibility\n");
			writer.write("generatedAt=" + Instant.now() + "\n");
			writer.write("reproducibilityKeys=datasetId,seed,locale,referenceInstant,periodMonths,distribution,products,payments,buyers,sellers,scenarioWeights,formats\n");
			writer.write("elapsedMillis=" + result.getElapsedMillis() + "\n");
			writer.write("scenarioWeightsAreTradeLevel=true\n");
			writer.write("scenarioWeightsDoNotEqualFinalPaymentStatusPercents=true\n");
			for (Map.Entry<String, Long> entry : result.getScenarioCounts().entrySet()) {
				writer.write("scenario." + entry.getKey() + "=" + entry.getValue() + "\n");
			}
			writer.write("excludedTables=payment_webhook,outbox_event,processed_event\n");
			writer.write("sqlIncludesIdColumn=false\n");
		}

		Path summary = datasetDir.resolve("summary.txt");
		try (BufferedWriter writer = Files.newBufferedWriter(summary, StandardCharsets.UTF_8)) {
			writer.write("datasetId=" + config.getDatasetId() + "\n");
			writer.write("payments=" + result.getPaymentCount() + "\n");
			writer.write("status_logs=" + result.getStatusLogCount() + "\n");
			writer.write("refunds=" + result.getRefundCount() + "\n");
			writer.write("trades=" + result.getTradeCount() + "\n");
			writer.write("logical_buyers=" + result.getBuyerCount() + "\n");
			writer.write("logical_products=" + result.getProductCount() + "\n");
			writer.write("elapsed_ms=" + result.getElapsedMillis() + "\n");
			writer.write("formats=");
			boolean first = true;
			for (OutputFormat format : config.getFormats()) {
				if (!first) {
					writer.write(",");
				}
				writer.write(format.name().toLowerCase());
				first = false;
			}
			writer.write("\n");
		}
	}
}
