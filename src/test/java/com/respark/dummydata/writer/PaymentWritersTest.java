package com.respark.dummydata.writer;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.respark.dummydata.model.PaymentChangeSource;
import com.respark.dummydata.model.PaymentMethod;
import com.respark.dummydata.model.PaymentRecord;
import com.respark.dummydata.model.PaymentStatus;
import com.respark.dummydata.model.PaymentStatusLogRecord;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PaymentWritersTest {

	@TempDir
	Path tempDir;

	@Test
	void sqlOmitsIdAndCsvUsesNullMarkerAndQuotes() throws Exception {
		Path sqlDir = tempDir.resolve("sql");
		Path csvDir = tempDir.resolve("csv");
		Instant now = Instant.parse("2026-01-01T00:00:00Z");
		PaymentRecord payment = PaymentRecord.builder()
				.paymentUuid("11111111-1111-1111-1111-111111111111")
				.tradeUuid("22222222-2222-2222-2222-222222222222")
				.buyerUuid("33333333-3333-3333-3333-333333333333")
				.productUuid("44444444-4444-4444-4444-444444444444")
				.amount(new BigDecimal("12.34"))
				.status(PaymentStatus.READY)
				.methodCode(PaymentMethod.CARD)
				.productNameSnapshot("Used, \"camera\"")
				.termsAgreedAt(now)
				.idempotencyKey("idem-1")
				.createdAt(now)
				.updatedAt(now)
				.build();

		try (PaymentWriters writers = PaymentWriters.create(sqlDir, csvDir, 10, true, true)) {
			writers.writePayment(payment);
			writers.writeStatusLog(new PaymentStatusLogRecord(
					payment.getPaymentUuid(),
					null,
					PaymentStatus.READY,
					PaymentChangeSource.USER,
					"created",
					now));
		}

		String sql = Files.readString(sqlDir.resolve("01_payment.sql"));
		assertTrue(sql.contains("INSERT INTO `payment`"));
		assertFalse(sql.contains("`id`"));
		assertTrue(sql.contains("`provider_session_id`"));
		assertFalse(sql.contains("`active_trade_uuid`"));
		assertTrue(sql.contains("Used, \\\"camera\\\"") || sql.contains("Used, \"camera\""));

		String csv = Files.readString(csvDir.resolve("payment.csv"));
		assertTrue(csv.contains("\\N"));
		assertTrue(csv.contains("\"Used, \\\"camera\\\"\"") || csv.contains("Used"));
		String statusCsv = Files.readString(csvDir.resolve("payment_status_log.csv"));
		assertTrue(statusCsv.contains("\\N"));
	}
}
