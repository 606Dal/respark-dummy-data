package com.respark.dummydata.writer;

import com.respark.dummydata.model.PaymentRecord;
import com.respark.dummydata.model.PaymentRefundRecord;
import com.respark.dummydata.model.PaymentStatusLogRecord;
import com.respark.dummydata.util.CsvEscaper;
import com.respark.dummydata.util.InstantFormat;
import com.respark.dummydata.util.SqlEscaper;
import java.io.Closeable;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class PaymentWriters implements Closeable {

	public static final String PAYMENT_COLUMNS = String.join(
			", ",
			"`payment_uuid`",
			"`trade_uuid`",
			"`buyer_uuid`",
			"`product_uuid`",
			"`amount`",
			"`currency_code`",
			"`method_code`",
			"`status`",
			"`provider_name`",
			"`provider_session_id`",
			"`provider_intent_id`",
			"`provider_charge_id`",
			"`product_name_snapshot`",
			"`terms_code`",
			"`terms_version`",
			"`terms_agreed_at`",
			"`idempotency_key`",
			"`approved_at`",
			"`failed_at`",
			"`canceled_at`",
			"`failure_code`",
			"`failure_reason`",
			"`version`",
			"`created_at`",
			"`updated_at`");

	public static final String STATUS_LOG_COLUMNS = String.join(
			", ",
			"`payment_uuid`",
			"`previous_status`",
			"`current_status`",
			"`change_source`",
			"`reason`",
			"`created_at`");

	public static final String REFUND_COLUMNS = String.join(
			", ",
			"`refund_uuid`",
			"`payment_uuid`",
			"`amount`",
			"`currency_code`",
			"`status`",
			"`reason`",
			"`provider_refund_id`",
			"`idempotency_key`",
			"`failure_reason`",
			"`completed_at`",
			"`created_at`",
			"`updated_at`");

	private final MultiRowSqlWriter<PaymentRecord> paymentSql;
	private final MultiRowSqlWriter<PaymentStatusLogRecord> statusLogSql;
	private final MultiRowSqlWriter<PaymentRefundRecord> refundSql;
	private final CsvTableWriter<PaymentRecord> paymentCsv;
	private final CsvTableWriter<PaymentStatusLogRecord> statusLogCsv;
	private final CsvTableWriter<PaymentRefundRecord> refundCsv;
	private final List<Closeable> closeables = new ArrayList<>();

	private PaymentWriters(
			MultiRowSqlWriter<PaymentRecord> paymentSql,
			MultiRowSqlWriter<PaymentStatusLogRecord> statusLogSql,
			MultiRowSqlWriter<PaymentRefundRecord> refundSql,
			CsvTableWriter<PaymentRecord> paymentCsv,
			CsvTableWriter<PaymentStatusLogRecord> statusLogCsv,
			CsvTableWriter<PaymentRefundRecord> refundCsv) {
		this.paymentSql = paymentSql;
		this.statusLogSql = statusLogSql;
		this.refundSql = refundSql;
		this.paymentCsv = paymentCsv;
		this.statusLogCsv = statusLogCsv;
		this.refundCsv = refundCsv;
		add(paymentSql);
		add(statusLogSql);
		add(refundSql);
		add(paymentCsv);
		add(statusLogCsv);
		add(refundCsv);
	}

	public static PaymentWriters create(Path sqlDir, Path csvDir, int insertBatchSize, boolean sql, boolean csv)
			throws IOException {
		MultiRowSqlWriter<PaymentRecord> paymentSql = null;
		MultiRowSqlWriter<PaymentStatusLogRecord> statusLogSql = null;
		MultiRowSqlWriter<PaymentRefundRecord> refundSql = null;
		CsvTableWriter<PaymentRecord> paymentCsv = null;
		CsvTableWriter<PaymentStatusLogRecord> statusLogCsv = null;
		CsvTableWriter<PaymentRefundRecord> refundCsv = null;

		if (sql) {
			paymentSql = new MultiRowSqlWriter<>(
					sqlDir.resolve("01_payment.sql"),
					"payment",
					PAYMENT_COLUMNS,
					PaymentWriters::paymentValues,
					insertBatchSize);
			statusLogSql = new MultiRowSqlWriter<>(
					sqlDir.resolve("02_payment_status_log.sql"),
					"payment_status_log",
					STATUS_LOG_COLUMNS,
					PaymentWriters::statusLogValues,
					insertBatchSize);
			refundSql = new MultiRowSqlWriter<>(
					sqlDir.resolve("03_payment_refund.sql"),
					"payment_refund",
					REFUND_COLUMNS,
					PaymentWriters::refundValues,
					insertBatchSize);
		}
		if (csv) {
			paymentCsv = new CsvTableWriter<>(
					csvDir.resolve("payment.csv"),
					"payment_uuid,trade_uuid,buyer_uuid,product_uuid,amount,currency_code,method_code,status,provider_name,provider_session_id,provider_intent_id,provider_charge_id,product_name_snapshot,terms_code,terms_version,terms_agreed_at,idempotency_key,approved_at,failed_at,canceled_at,failure_code,failure_reason,version,created_at,updated_at",
					PaymentWriters::paymentCsvRow);
			statusLogCsv = new CsvTableWriter<>(
					csvDir.resolve("payment_status_log.csv"),
					"payment_uuid,previous_status,current_status,change_source,reason,created_at",
					PaymentWriters::statusLogCsvRow);
			refundCsv = new CsvTableWriter<>(
					csvDir.resolve("payment_refund.csv"),
					"refund_uuid,payment_uuid,amount,currency_code,status,reason,provider_refund_id,idempotency_key,failure_reason,completed_at,created_at,updated_at",
					PaymentWriters::refundCsvRow);
		}
		return new PaymentWriters(paymentSql, statusLogSql, refundSql, paymentCsv, statusLogCsv, refundCsv);
	}

	public void writePayment(PaymentRecord record) throws IOException {
		if (paymentSql != null) {
			paymentSql.write(record);
		}
		if (paymentCsv != null) {
			paymentCsv.write(record);
		}
	}

	public void writeStatusLog(PaymentStatusLogRecord record) throws IOException {
		if (statusLogSql != null) {
			statusLogSql.write(record);
		}
		if (statusLogCsv != null) {
			statusLogCsv.write(record);
		}
	}

	public void writeRefund(PaymentRefundRecord record) throws IOException {
		if (refundSql != null) {
			refundSql.write(record);
		}
		if (refundCsv != null) {
			refundCsv.write(record);
		}
	}

	public long paymentCount() {
		return count(paymentSql, paymentCsv);
	}

	public long statusLogCount() {
		return count(statusLogSql, statusLogCsv);
	}

	public long refundCount() {
		return count(refundSql, refundCsv);
	}

	private static long count(MultiRowSqlWriter<?> sql, CsvTableWriter<?> csv) {
		if (sql != null) {
			return sql.getWrittenRows();
		}
		if (csv != null) {
			return csv.getWrittenRows();
		}
		return 0L;
	}

	private void add(Closeable closeable) {
		if (closeable != null) {
			closeables.add(closeable);
		}
	}

	@Override
	public void close() throws IOException {
		IOException first = null;
		for (Closeable closeable : closeables) {
			try {
				closeable.close();
			} catch (IOException ex) {
				if (first == null) {
					first = ex;
				}
			}
		}
		if (first != null) {
			throw first;
		}
	}

	static String paymentValues(PaymentRecord r) {
		return String.join(
				", ",
				SqlEscaper.quote(r.getPaymentUuid()),
				SqlEscaper.quote(r.getTradeUuid()),
				SqlEscaper.quote(r.getBuyerUuid()),
				SqlEscaper.quote(r.getProductUuid()),
				r.getAmount().toPlainString(),
				SqlEscaper.quote(r.getCurrencyCode()),
				SqlEscaper.quote(r.getMethodCode().name()),
				SqlEscaper.quote(r.getStatus().name()),
				SqlEscaper.quote(r.getProviderName()),
				SqlEscaper.quoteNullable(r.getProviderSessionId()),
				SqlEscaper.quoteNullable(r.getProviderIntentId()),
				SqlEscaper.quoteNullable(r.getProviderChargeId()),
				SqlEscaper.quote(r.getProductNameSnapshot()),
				SqlEscaper.quote(r.getTermsCode()),
				SqlEscaper.quote(r.getTermsVersion()),
				InstantFormat.sqlLiteral(r.getTermsAgreedAt()),
				SqlEscaper.quote(r.getIdempotencyKey()),
				InstantFormat.sqlLiteral(r.getApprovedAt()),
				InstantFormat.sqlLiteral(r.getFailedAt()),
				InstantFormat.sqlLiteral(r.getCanceledAt()),
				SqlEscaper.quoteNullable(r.getFailureCode()),
				SqlEscaper.quoteNullable(r.getFailureReason()),
				Long.toString(r.getVersion()),
				InstantFormat.sqlLiteral(r.getCreatedAt()),
				InstantFormat.sqlLiteral(r.getUpdatedAt()));
	}

	static String statusLogValues(PaymentStatusLogRecord r) {
		return String.join(
				", ",
				SqlEscaper.quote(r.getPaymentUuid()),
				r.getPreviousStatus() == null ? "NULL" : SqlEscaper.quote(r.getPreviousStatus().name()),
				SqlEscaper.quote(r.getCurrentStatus().name()),
				SqlEscaper.quote(r.getChangeSource().name()),
				SqlEscaper.quoteNullable(r.getReason()),
				InstantFormat.sqlLiteral(r.getCreatedAt()));
	}

	static String refundValues(PaymentRefundRecord r) {
		return String.join(
				", ",
				SqlEscaper.quote(r.getRefundUuid()),
				SqlEscaper.quote(r.getPaymentUuid()),
				r.getAmount().toPlainString(),
				SqlEscaper.quote(r.getCurrencyCode()),
				SqlEscaper.quote(r.getStatus().name()),
				SqlEscaper.quote(r.getReason()),
				SqlEscaper.quoteNullable(r.getProviderRefundId()),
				SqlEscaper.quote(r.getIdempotencyKey()),
				SqlEscaper.quoteNullable(r.getFailureReason()),
				InstantFormat.sqlLiteral(r.getCompletedAt()),
				InstantFormat.sqlLiteral(r.getCreatedAt()),
				InstantFormat.sqlLiteral(r.getUpdatedAt()));
	}

	static String paymentCsvRow(PaymentRecord r) {
		return String.join(
				",",
				CsvEscaper.field(r.getPaymentUuid()),
				CsvEscaper.field(r.getTradeUuid()),
				CsvEscaper.field(r.getBuyerUuid()),
				CsvEscaper.field(r.getProductUuid()),
				CsvEscaper.field(r.getAmount().toPlainString()),
				CsvEscaper.field(r.getCurrencyCode()),
				CsvEscaper.field(r.getMethodCode().name()),
				CsvEscaper.field(r.getStatus().name()),
				CsvEscaper.field(r.getProviderName()),
				CsvEscaper.nullable(r.getProviderSessionId()),
				CsvEscaper.nullable(r.getProviderIntentId()),
				CsvEscaper.nullable(r.getProviderChargeId()),
				CsvEscaper.field(r.getProductNameSnapshot()),
				CsvEscaper.field(r.getTermsCode()),
				CsvEscaper.field(r.getTermsVersion()),
				CsvEscaper.field(InstantFormat.toMysql(r.getTermsAgreedAt())),
				CsvEscaper.field(r.getIdempotencyKey()),
				CsvEscaper.nullable(InstantFormat.toMysql(r.getApprovedAt())),
				CsvEscaper.nullable(InstantFormat.toMysql(r.getFailedAt())),
				CsvEscaper.nullable(InstantFormat.toMysql(r.getCanceledAt())),
				CsvEscaper.nullable(r.getFailureCode()),
				CsvEscaper.nullable(r.getFailureReason()),
				CsvEscaper.field(Long.toString(r.getVersion())),
				CsvEscaper.field(InstantFormat.toMysql(r.getCreatedAt())),
				CsvEscaper.field(InstantFormat.toMysql(r.getUpdatedAt())));
	}

	static String statusLogCsvRow(PaymentStatusLogRecord r) {
		return String.join(
				",",
				CsvEscaper.field(r.getPaymentUuid()),
				CsvEscaper.nullable(r.getPreviousStatus() == null ? null : r.getPreviousStatus().name()),
				CsvEscaper.field(r.getCurrentStatus().name()),
				CsvEscaper.field(r.getChangeSource().name()),
				CsvEscaper.nullable(r.getReason()),
				CsvEscaper.field(InstantFormat.toMysql(r.getCreatedAt())));
	}

	static String refundCsvRow(PaymentRefundRecord r) {
		return String.join(
				",",
				CsvEscaper.field(r.getRefundUuid()),
				CsvEscaper.field(r.getPaymentUuid()),
				CsvEscaper.field(r.getAmount().toPlainString()),
				CsvEscaper.field(r.getCurrencyCode()),
				CsvEscaper.field(r.getStatus().name()),
				CsvEscaper.field(r.getReason()),
				CsvEscaper.nullable(r.getProviderRefundId()),
				CsvEscaper.field(r.getIdempotencyKey()),
				CsvEscaper.nullable(r.getFailureReason()),
				CsvEscaper.nullable(InstantFormat.toMysql(r.getCompletedAt())),
				CsvEscaper.field(InstantFormat.toMysql(r.getCreatedAt())),
				CsvEscaper.field(InstantFormat.toMysql(r.getUpdatedAt())));
	}
}
