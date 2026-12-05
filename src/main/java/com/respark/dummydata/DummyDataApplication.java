package com.respark.dummydata;

import com.respark.dummydata.config.CliArguments;
import com.respark.dummydata.config.GenerationConfig;
import com.respark.dummydata.generator.GenerationResult;
import com.respark.dummydata.generator.PaymentDataGenerator;
import java.nio.file.Path;

public final class DummyDataApplication {

	private DummyDataApplication() {
	}

	public static void main(String[] args) {
		try {
			Path projectRoot = resolveProjectRoot();
			GenerationConfig config = CliArguments.parse(args, projectRoot);
			System.out.println("Generating payment dummy data");
			System.out.println("datasetId=" + config.getDatasetId());
			System.out.println("preset=" + config.getPresetName());
			System.out.println("seed=" + config.getSeed());
			System.out.println("products=" + config.getProducts());
			System.out.println("paymentsTarget=" + config.getPayments());
			System.out.println("output=" + config.getDatasetDirectory());
			System.out.println("logicalUuidOnly=" + config.isLogicalUuidOnly());

			GenerationResult result = new PaymentDataGenerator(config).generate();

			System.out.println("done");
			System.out.println("payments=" + result.getPaymentCount());
			System.out.println("statusLogs=" + result.getStatusLogCount());
			System.out.println("refunds=" + result.getRefundCount());
			System.out.println("trades=" + result.getTradeCount());
			System.out.println("elapsedMs=" + result.getElapsedMillis());
			System.out.println("datasetDir=" + result.getDatasetDirectory());
		} catch (CliArguments.HelpRequestedException help) {
			System.exit(0);
		} catch (Exception ex) {
			System.err.println("Generation failed: " + ex.getMessage());
			System.err.println(
					"Existing final datasets are never overwritten. "
							+ "If a temporary directory is mentioned above, inspect it under output/.tmp/.");
			ex.printStackTrace(System.err);
			System.exit(1);
		}
	}

	static Path resolveProjectRoot() {
		Path cwd = Path.of("").toAbsolutePath().normalize();
		if (cwd.getFileName() != null && "dummy-data".equals(cwd.getFileName().toString())) {
			return cwd;
		}
		Path nested = cwd.resolve("dummy-data");
		if (java.nio.file.Files.isDirectory(nested.resolve("config").resolve("presets"))) {
			return nested;
		}
		return cwd;
	}
}
