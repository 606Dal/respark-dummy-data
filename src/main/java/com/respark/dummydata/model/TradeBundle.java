package com.respark.dummydata.model;

import com.respark.dummydata.config.PaymentScenarioType;
import java.util.ArrayList;
import java.util.List;

public final class TradeBundle {

	private final String tradeUuid;
	private final String buyerUuid;
	private final String sellerUuid;
	private final String productUuid;
	private final PaymentScenarioType scenarioType;
	private final List<PaymentRecord> payments = new ArrayList<>();
	private final List<PaymentStatusLogRecord> statusLogs = new ArrayList<>();
	private final List<PaymentRefundRecord> refunds = new ArrayList<>();

	public TradeBundle(
			String tradeUuid,
			String buyerUuid,
			String sellerUuid,
			String productUuid,
			PaymentScenarioType scenarioType) {
		this.tradeUuid = tradeUuid;
		this.buyerUuid = buyerUuid;
		this.sellerUuid = sellerUuid;
		this.productUuid = productUuid;
		this.scenarioType = scenarioType;
	}

	public String getTradeUuid() {
		return tradeUuid;
	}

	public String getBuyerUuid() {
		return buyerUuid;
	}

	public String getSellerUuid() {
		return sellerUuid;
	}

	public String getProductUuid() {
		return productUuid;
	}

	public PaymentScenarioType getScenarioType() {
		return scenarioType;
	}

	public List<PaymentRecord> getPayments() {
		return payments;
	}

	public List<PaymentStatusLogRecord> getStatusLogs() {
		return statusLogs;
	}

	public List<PaymentRefundRecord> getRefunds() {
		return refunds;
	}

	public void addPayment(PaymentRecord payment) {
		payments.add(payment);
	}

	public void addStatusLog(PaymentStatusLogRecord log) {
		statusLogs.add(log);
	}

	public void addRefund(PaymentRefundRecord refund) {
		refunds.add(refund);
	}
}
