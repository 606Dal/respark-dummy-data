package com.respark.dummydata.config;

import com.respark.dummydata.util.DatasetIds;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;

public final class CliArguments {

	private CliArguments() {
	}

	public static GenerationConfig parse(String[] args, Path projectRoot) throws Exception {
		String preset = "small";
		Long seed = null;
		Integer products = null;
		Integer payments = null;
		Integer buyers = null;
		Integer sellers = null;
		String format = null;
		String localeTag = null;
		String datasetId = null;
		String referenceDate = null;
		Integer periodMonths = null;
		String distribution = null;
		Integer insertBatchSize = null;
		Integer cleanupBatchSize = null;

		List<String> unknown = new ArrayList<>();
		for (int i = 0; i < args.length; i++) {
			String arg = args[i];
			switch (arg) {
				case "--preset" -> preset = requireValue(args, ++i, arg).toLowerCase(Locale.ROOT);
				case "--seed" -> seed = parseLong(requireValue(args, ++i, arg), "--seed");
				case "--products" -> products = parsePositiveInt(requireValue(args, ++i, arg), "--products");
				case "--payments" -> payments = parsePositiveInt(requireValue(args, ++i, arg), "--payments");
				case "--buyers" -> buyers = parseMinInt(requireValue(args, ++i, arg), "--buyers", 2);
				case "--sellers" -> sellers = parsePositiveInt(requireValue(args, ++i, arg), "--sellers");
				case "--format" -> format = requireValue(args, ++i, arg);
				case "--locale" -> localeTag = requireValue(args, ++i, arg);
				case "--dataset-id" -> datasetId = DatasetIds.requireValid(requireValue(args, ++i, arg));
				case "--reference-date" -> referenceDate = requireValue(args, ++i, arg);
				case "--period-months" -> periodMonths = parseMinInt(requireValue(args, ++i, arg), "--period-months", 1);
				case "--distribution" -> distribution = requireValue(args, ++i, arg);
				case "--insert-batch-size" ->
					insertBatchSize = parsePositiveInt(requireValue(args, ++i, arg), "--insert-batch-size");
				case "--cleanup-batch-size" ->
					cleanupBatchSize = parsePositiveInt(requireValue(args, ++i, arg), "--cleanup-batch-size");
				case "--help", "-h" -> {
					printHelp();
					throw new HelpRequestedException();
				}
				default -> unknown.add(arg);
			}
		}
		if (!unknown.isEmpty()) {
			throw new IllegalArgumentException("Unknown arguments: " + unknown + ". Use --help for options.");
		}

		GenerationConfig.Builder builder = GenerationConfig.builder().projectRoot(projectRoot).presetName(preset);

		Properties properties = PresetLoader.load(projectRoot, preset);
		PresetLoader.apply(properties, builder);

		builder.seed(seed != null ? seed : 42L);
		if (products != null) {
			builder.products(products);
		}
		if (payments != null) {
			builder.payments(payments);
		}
		if (buyers != null) {
			builder.buyers(buyers);
		}
		if (sellers != null) {
			builder.sellers(sellers);
		}
		if (format != null) {
			builder.formats(OutputFormat.parse(format));
		}
		if (localeTag != null) {
			Locale locale = Locale.forLanguageTag(localeTag);
			if (locale.getLanguage() == null || locale.getLanguage().isBlank()) {
				throw new IllegalArgumentException("Invalid --locale: " + localeTag);
			}
			builder.locale(locale);
		}
		if (datasetId != null) {
			builder.datasetId(datasetId);
		}
		if (referenceDate != null) {
			try {
				LocalDate date = LocalDate.parse(referenceDate);
				builder.referenceInstant(date.atStartOfDay().toInstant(ZoneOffset.UTC));
			} catch (Exception ex) {
				throw new IllegalArgumentException(
						"Invalid --reference-date (expected yyyy-MM-dd): " + referenceDate, ex);
			}
		}
		if (periodMonths != null) {
			if (periodMonths > 120) {
				throw new IllegalArgumentException("--period-months must be <= 120");
			}
			builder.periodMonths(periodMonths);
		}
		if (distribution != null) {
			builder.distributionMode(DistributionMode.from(distribution));
		}
		if (insertBatchSize != null) {
			builder.insertBatchSize(insertBatchSize);
		}
		if (cleanupBatchSize != null) {
			builder.cleanupBatchSize(cleanupBatchSize);
		}

		builder.outputRoot(projectRoot.resolve("output"));
		builder.logicalUuidOnly(true);
		return builder.build();
	}

	private static String requireValue(String[] args, int index, String option) {
		if (index >= args.length) {
			throw new IllegalArgumentException("Missing value for " + option);
		}
		return args[index];
	}

	private static int parsePositiveInt(String raw, String option) {
		return parseMinInt(raw, option, 1);
	}

	private static int parseMinInt(String raw, String option, int min) {
		try {
			int value = Integer.parseInt(raw.trim());
			if (value < min) {
				throw new IllegalArgumentException(option + " must be >= " + min + " (got " + value + ")");
			}
			return value;
		} catch (NumberFormatException ex) {
			throw new IllegalArgumentException(option + " must be an integer (got '" + raw + "')", ex);
		}
	}

	private static long parseLong(String raw, String option) {
		try {
			return Long.parseLong(raw.trim());
		} catch (NumberFormatException ex) {
			throw new IllegalArgumentException(option + " must be a long integer (got '" + raw + "')", ex);
		}
	}

	public static void printHelp() {
		System.out.println("""
				ReSpark dummy-data generator (payment v1)

				Usage:
				  ./gradlew run --args="--preset small --seed 42"
				  ./gradlew run --args="--products 1000 --payments 1200 --seed 7 --dataset-id demo-01"

				Options:
				  --preset <small|medium|large|xl|custom>
				  --products <n>=1           logical product UUID count
				  --payments <n>=1           exact payment row count
				  --buyers <n>=2 --sellers <n>=1
				  --seed <long>              default 42
				  --locale <tag>             default en-US
				  --reference-date <yyyy-MM-dd>
				  --period-months <1..120>
				  --distribution <uniform|biased>
				  --format <sql,csv>
				  --dataset-id <id>          [A-Za-z0-9][A-Za-z0-9._-]* ; included in generated ids
				  --insert-batch-size <n>=1
				  --cleanup-batch-size <n>=1
				  --help

				Notes:
				  Scenario weights choose trade scenarios, not exact final payment-status %.
				  Existing output/<dataset-id> is never overwritten.
				  manifest generatedAt is wall-clock and is not part of data reproducibility.
				""");
	}

	public static final class HelpRequestedException extends RuntimeException {
		private static final long serialVersionUID = 1L;
	}
}
