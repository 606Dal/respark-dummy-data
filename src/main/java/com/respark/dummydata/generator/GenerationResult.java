package com.respark.dummydata.generator;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class GenerationResult {

	private final Path datasetDirectory;
	private final long paymentCount;
	private final long statusLogCount;
	private final long refundCount;
	private final long tradeCount;
	private final long buyerCount;
	private final long productCount;
	private final Map<String, Long> scenarioCounts;
	private final long elapsedMillis;

	public GenerationResult(
			Path datasetDirectory,
			long paymentCount,
			long statusLogCount,
			long refundCount,
			long tradeCount,
			long buyerCount,
			long productCount,
			Map<String, Long> scenarioCounts,
			long elapsedMillis) {
		this.datasetDirectory = datasetDirectory;
		this.paymentCount = paymentCount;
		this.statusLogCount = statusLogCount;
		this.refundCount = refundCount;
		this.tradeCount = tradeCount;
		this.buyerCount = buyerCount;
		this.productCount = productCount;
		this.scenarioCounts = Map.copyOf(scenarioCounts);
		this.elapsedMillis = elapsedMillis;
	}

	public Path getDatasetDirectory() {
		return datasetDirectory;
	}

	public long getPaymentCount() {
		return paymentCount;
	}

	public long getStatusLogCount() {
		return statusLogCount;
	}

	public long getRefundCount() {
		return refundCount;
	}

	public long getTradeCount() {
		return tradeCount;
	}

	public long getBuyerCount() {
		return buyerCount;
	}

	public long getProductCount() {
		return productCount;
	}

	public Map<String, Long> getScenarioCounts() {
		return scenarioCounts;
	}

	public long getElapsedMillis() {
		return elapsedMillis;
	}

	public Map<String, Object> toSummaryMap() {
		Map<String, Object> summary = new LinkedHashMap<>();
		summary.put("datasetDirectory", datasetDirectory.toString());
		summary.put("payments", paymentCount);
		summary.put("statusLogs", statusLogCount);
		summary.put("refunds", refundCount);
		summary.put("trades", tradeCount);
		summary.put("buyers", buyerCount);
		summary.put("products", productCount);
		summary.put("elapsedMillis", elapsedMillis);
		summary.put("scenarios", scenarioCounts);
		return summary;
	}
}
