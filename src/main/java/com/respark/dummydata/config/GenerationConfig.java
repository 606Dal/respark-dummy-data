package com.respark.dummydata.config;

import com.respark.dummydata.util.DatasetIds;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class GenerationConfig {

	private final String presetName;
	private final String datasetId;
	private final long seed;
	private final Locale locale;
	private final Instant referenceInstant;
	private final int periodMonths;
	private final int products;
	private final int payments;
	private final int buyers;
	private final int sellers;
	private final Map<PaymentScenarioType, Integer> scenarioWeights;
	private final DistributionMode distributionMode;
	private final Set<OutputFormat> formats;
	private final int insertBatchSize;
	private final int cleanupBatchSize;
	private final Path projectRoot;
	private final Path outputRoot;
	private final boolean logicalUuidOnly;

	private GenerationConfig(Builder builder) {
		this.presetName = builder.presetName;
		this.datasetId = builder.datasetId;
		this.seed = builder.seed;
		this.locale = builder.locale;
		this.referenceInstant = builder.referenceInstant;
		this.periodMonths = builder.periodMonths;
		this.products = builder.products;
		this.payments = builder.payments;
		this.buyers = builder.buyers;
		this.sellers = builder.sellers;
		this.scenarioWeights = Map.copyOf(builder.scenarioWeights);
		this.distributionMode = builder.distributionMode;
		this.formats = Set.copyOf(builder.formats);
		this.insertBatchSize = builder.insertBatchSize;
		this.cleanupBatchSize = builder.cleanupBatchSize;
		this.projectRoot = builder.projectRoot;
		this.outputRoot = builder.outputRoot;
		this.logicalUuidOnly = builder.logicalUuidOnly;
	}

	public String getPresetName() {
		return presetName;
	}

	public String getDatasetId() {
		return datasetId;
	}

	public long getSeed() {
		return seed;
	}

	public Locale getLocale() {
		return locale;
	}

	public Instant getReferenceInstant() {
		return referenceInstant;
	}

	public int getPeriodMonths() {
		return periodMonths;
	}

	public int getProducts() {
		return products;
	}

	public int getPayments() {
		return payments;
	}

	public int getBuyers() {
		return buyers;
	}

	public int getSellers() {
		return sellers;
	}

	public Map<PaymentScenarioType, Integer> getScenarioWeights() {
		return scenarioWeights;
	}

	public DistributionMode getDistributionMode() {
		return distributionMode;
	}

	public Set<OutputFormat> getFormats() {
		return formats;
	}

	public int getInsertBatchSize() {
		return insertBatchSize;
	}

	public int getCleanupBatchSize() {
		return cleanupBatchSize;
	}

	public Path getProjectRoot() {
		return projectRoot;
	}

	public Path getOutputRoot() {
		return outputRoot;
	}

	public Path getDatasetDirectory() {
		return outputRoot.resolve(datasetId);
	}

	public boolean isLogicalUuidOnly() {
		return logicalUuidOnly;
	}

	public static Builder builder() {
		return new Builder();
	}

	public static final class Builder {
		private String presetName = "custom";
		private String datasetId;
		private long seed = 42L;
		private Locale locale = Locale.US;
		private Instant referenceInstant = LocalDate.of(2026, 12, 5).atStartOfDay().toInstant(ZoneOffset.UTC);
		private int periodMonths = 6;
		private int products = 100;
		private int payments = 100;
		private int buyers = 50;
		private int sellers = 30;
		private final Map<PaymentScenarioType, Integer> scenarioWeights = new EnumMap<>(PaymentScenarioType.class);
		private DistributionMode distributionMode = DistributionMode.UNIFORM;
		private Set<OutputFormat> formats = Set.of(OutputFormat.SQL, OutputFormat.CSV);
		private int insertBatchSize = 100;
		private int cleanupBatchSize = 200;
		private Path projectRoot = Path.of(".").toAbsolutePath().normalize();
		private Path outputRoot;
		private boolean logicalUuidOnly = true;

		public Builder presetName(String presetName) {
			this.presetName = Objects.requireNonNull(presetName);
			return this;
		}

		public Builder datasetId(String datasetId) {
			this.datasetId = DatasetIds.requireValid(datasetId);
			return this;
		}

		public Builder seed(long seed) {
			this.seed = seed;
			return this;
		}

		public Builder locale(Locale locale) {
			this.locale = Objects.requireNonNull(locale);
			return this;
		}

		public Builder referenceInstant(Instant referenceInstant) {
			this.referenceInstant = Objects.requireNonNull(referenceInstant);
			return this;
		}

		public Builder periodMonths(int periodMonths) {
			this.periodMonths = periodMonths;
			return this;
		}

		public Builder products(int products) {
			this.products = products;
			return this;
		}

		public Builder payments(int payments) {
			this.payments = payments;
			return this;
		}

		public Builder buyers(int buyers) {
			this.buyers = buyers;
			return this;
		}

		public Builder sellers(int sellers) {
			this.sellers = sellers;
			return this;
		}

		public Builder scenarioWeight(PaymentScenarioType type, int weight) {
			this.scenarioWeights.put(type, Math.max(0, weight));
			return this;
		}

		public Builder distributionMode(DistributionMode distributionMode) {
			this.distributionMode = Objects.requireNonNull(distributionMode);
			return this;
		}

		public Builder formats(Set<OutputFormat> formats) {
			this.formats = Objects.requireNonNull(formats);
			return this;
		}

		public Builder insertBatchSize(int insertBatchSize) {
			this.insertBatchSize = insertBatchSize;
			return this;
		}

		public Builder cleanupBatchSize(int cleanupBatchSize) {
			this.cleanupBatchSize = cleanupBatchSize;
			return this;
		}

		public Builder projectRoot(Path projectRoot) {
			this.projectRoot = Objects.requireNonNull(projectRoot).toAbsolutePath().normalize();
			return this;
		}

		public Builder outputRoot(Path outputRoot) {
			this.outputRoot = Objects.requireNonNull(outputRoot).toAbsolutePath().normalize();
			return this;
		}

		public Builder logicalUuidOnly(boolean logicalUuidOnly) {
			this.logicalUuidOnly = logicalUuidOnly;
			return this;
		}

		public GenerationConfig build() {
			if (scenarioWeights.isEmpty()) {
				applyDefaultWeights();
			}
			if (outputRoot == null) {
				outputRoot = projectRoot.resolve("output");
			}
			if (datasetId == null || datasetId.isBlank()) {
				datasetId = DatasetIds.requireValid("ds-seed" + seed + "-" + presetName);
			} else {
				datasetId = DatasetIds.requireValid(datasetId);
			}
			if (products < 1) {
				throw new IllegalArgumentException("products must be >= 1");
			}
			if (payments < 1) {
				throw new IllegalArgumentException("payments must be >= 1");
			}
			if (buyers < 2) {
				throw new IllegalArgumentException("buyers must be >= 2");
			}
			if (sellers < 1) {
				throw new IllegalArgumentException("sellers must be >= 1");
			}
			if (periodMonths < 1 || periodMonths > 120) {
				throw new IllegalArgumentException("period.months must be between 1 and 120");
			}
			if (insertBatchSize < 1 || cleanupBatchSize < 1) {
				throw new IllegalArgumentException("batch sizes must be >= 1");
			}
			if (formats == null || formats.isEmpty()) {
				throw new IllegalArgumentException("at least one output format is required");
			}
			DatasetIds.assertUnderOutput(outputRoot, outputRoot.resolve(datasetId));
			return new GenerationConfig(this);
		}

		private void applyDefaultWeights() {
			scenarioWeight(PaymentScenarioType.READY, 5);
			scenarioWeight(PaymentScenarioType.PROCESSING, 5);
			scenarioWeight(PaymentScenarioType.SUCCEEDED_NO_REFUND, 40);
			scenarioWeight(PaymentScenarioType.FAILED, 12);
			scenarioWeight(PaymentScenarioType.CANCELED, 8);
			scenarioWeight(PaymentScenarioType.FAILED_THEN_RETRY_SUCCEEDED, 8);
			scenarioWeight(PaymentScenarioType.CANCELED_THEN_RETRY_SUCCEEDED, 2);
			scenarioWeight(PaymentScenarioType.REFUND_READY, 4);
			scenarioWeight(PaymentScenarioType.REFUND_PROCESSING, 3);
			scenarioWeight(PaymentScenarioType.REFUND_FAILED, 3);
			scenarioWeight(PaymentScenarioType.REFUND_SUCCEEDED, 6);
			scenarioWeight(PaymentScenarioType.REFUND_FAILED_THEN_RETRY, 2);
			scenarioWeight(PaymentScenarioType.REFUND_FAILED_THEN_RETRY_SUCCEEDED, 2);
		}
	}
}
