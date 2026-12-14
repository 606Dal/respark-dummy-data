package com.respark.dummydata.generator;

import com.respark.dummydata.util.SqlEscaper;
import java.io.BufferedWriter;
import java.io.Closeable;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Streams generated identifiers into mapping files and chunked DELETE scripts.
 * Cleanup never uses TRUNCATE or unconditional DELETE.
 */
public final class MappingAndCleanupWriter implements Closeable {

	private final BufferedWriter buyers;
	private final BufferedWriter sellers;
	private final BufferedWriter products;
	private final BufferedWriter trades;
	private final BufferedWriter payments;
	private final BufferedWriter refunds;
	private final BufferedWriter statusLogPayments;
	private final BufferedWriter tradePaymentBindings;
	private final Path cleanupDir;
	private final int cleanupBatchSize;

	private final List<String> paymentUuidBuffer = new ArrayList<>();
	private final List<String> refundUuidBuffer = new ArrayList<>();
	private int paymentCleanupPart;
	private int refundCleanupPart;
	private int statusCleanupPart;

	public MappingAndCleanupWriter(Path mappingDir, Path cleanupDir, int cleanupBatchSize) throws IOException {
		Files.createDirectories(mappingDir);
		Files.createDirectories(cleanupDir);
		this.cleanupDir = cleanupDir;
		this.cleanupBatchSize = cleanupBatchSize;
		this.buyers = Files.newBufferedWriter(mappingDir.resolve("buyers.csv"), StandardCharsets.UTF_8);
		this.sellers = Files.newBufferedWriter(mappingDir.resolve("sellers.csv"), StandardCharsets.UTF_8);
		this.products = Files.newBufferedWriter(mappingDir.resolve("products.csv"), StandardCharsets.UTF_8);
		this.trades = Files.newBufferedWriter(mappingDir.resolve("trades.csv"), StandardCharsets.UTF_8);
		this.payments = Files.newBufferedWriter(mappingDir.resolve("payments.csv"), StandardCharsets.UTF_8);
		this.refunds = Files.newBufferedWriter(mappingDir.resolve("refunds.csv"), StandardCharsets.UTF_8);
		this.statusLogPayments =
				Files.newBufferedWriter(mappingDir.resolve("status_log_payment_uuids.csv"), StandardCharsets.UTF_8);
		this.tradePaymentBindings =
				Files.newBufferedWriter(mappingDir.resolve("trade_payment_bindings.csv"), StandardCharsets.UTF_8);

		buyers.write("buyer_uuid\n");
		sellers.write("seller_uuid\n");
		products.write("product_uuid\n");
		trades.write("trade_uuid,buyer_uuid,seller_uuid,product_uuid,scenario\n");
		payments.write("payment_uuid,trade_uuid,status\n");
		refunds.write("refund_uuid,payment_uuid,status\n");
		statusLogPayments.write("payment_uuid\n");
		tradePaymentBindings.write("trade_uuid,payment_uuid,payment_status,amount\n");

		try (BufferedWriter readme = Files.newBufferedWriter(cleanupDir.resolve("README.txt"), StandardCharsets.UTF_8)) {
			readme.write("Run delete scripts in order:\n");
			readme.write("1) 01_delete_payment_refund_*.sql\n");
			readme.write("2) 02_delete_payment_status_log_*.sql\n");
			readme.write("3) 03_delete_payment_*.sql\n");
			readme.write("These scripts delete only UUIDs from this dataset mapping.\n");
			readme.write("Do not run TRUNCATE or unconditional DELETE.\n");
		}
	}

	public void writeBuyer(String uuid) throws IOException {
		buyers.write(uuid);
		buyers.write('\n');
	}

	public void writeSeller(String uuid) throws IOException {
		sellers.write(uuid);
		sellers.write('\n');
	}

	public void writeProduct(String uuid) throws IOException {
		products.write(uuid);
		products.write('\n');
	}

	public void writeTrade(
			String tradeUuid, String buyerUuid, String sellerUuid, String productUuid, String scenario)
			throws IOException {
		trades.write(tradeUuid);
		trades.write(',');
		trades.write(buyerUuid);
		trades.write(',');
		trades.write(sellerUuid);
		trades.write(',');
		trades.write(productUuid);
		trades.write(',');
		trades.write(scenario);
		trades.write('\n');
	}

	public void writeTradePaymentBinding(
			String tradeUuid, String paymentUuid, String paymentStatus, String amount) throws IOException {
		tradePaymentBindings.write(tradeUuid);
		tradePaymentBindings.write(',');
		tradePaymentBindings.write(paymentUuid);
		tradePaymentBindings.write(',');
		tradePaymentBindings.write(paymentStatus);
		tradePaymentBindings.write(',');
		tradePaymentBindings.write(amount);
		tradePaymentBindings.write('\n');
	}

	public void writePayment(String paymentUuid, String tradeUuid, String status) throws IOException {
		payments.write(paymentUuid);
		payments.write(',');
		payments.write(tradeUuid);
		payments.write(',');
		payments.write(status);
		payments.write('\n');
		paymentUuidBuffer.add(paymentUuid);
		statusLogPayments.write(paymentUuid);
		statusLogPayments.write('\n');
		if (paymentUuidBuffer.size() >= cleanupBatchSize) {
			flushPaymentCleanup();
		}
	}

	public void writeRefund(String refundUuid, String paymentUuid, String status) throws IOException {
		refunds.write(refundUuid);
		refunds.write(',');
		refunds.write(paymentUuid);
		refunds.write(',');
		refunds.write(status);
		refunds.write('\n');
		refundUuidBuffer.add(refundUuid);
		if (refundUuidBuffer.size() >= cleanupBatchSize) {
			flushRefundCleanup();
		}
	}

	private void flushRefundCleanup() throws IOException {
		if (refundUuidBuffer.isEmpty()) {
			return;
		}
		refundCleanupPart++;
		Path file = cleanupDir.resolve(String.format("01_delete_payment_refund_%03d.sql", refundCleanupPart));
		try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
			writer.write("DELETE FROM `payment_refund` WHERE `refund_uuid` IN (\n");
			writeInList(writer, refundUuidBuffer);
			writer.write(");\n");
		}
		refundUuidBuffer.clear();
	}

	private void flushPaymentCleanup() throws IOException {
		if (paymentUuidBuffer.isEmpty()) {
			return;
		}
		statusCleanupPart++;
		paymentCleanupPart++;
		List<String> chunk = new ArrayList<>(paymentUuidBuffer);

		Path statusFile =
				cleanupDir.resolve(String.format("02_delete_payment_status_log_%03d.sql", statusCleanupPart));
		try (BufferedWriter writer = Files.newBufferedWriter(statusFile, StandardCharsets.UTF_8)) {
			writer.write("DELETE FROM `payment_status_log` WHERE `payment_uuid` IN (\n");
			writeInList(writer, chunk);
			writer.write(");\n");
		}

		Path paymentFile = cleanupDir.resolve(String.format("03_delete_payment_%03d.sql", paymentCleanupPart));
		try (BufferedWriter writer = Files.newBufferedWriter(paymentFile, StandardCharsets.UTF_8)) {
			writer.write("DELETE FROM `payment` WHERE `payment_uuid` IN (\n");
			writeInList(writer, chunk);
			writer.write(");\n");
		}
		paymentUuidBuffer.clear();
	}

	private static void writeInList(BufferedWriter writer, List<String> uuids) throws IOException {
		for (int i = 0; i < uuids.size(); i++) {
			writer.write("  ");
			writer.write(SqlEscaper.quote(uuids.get(i)));
			writer.write(i + 1 < uuids.size() ? ",\n" : "\n");
		}
	}

	@Override
	public void close() throws IOException {
		flushRefundCleanup();
		flushPaymentCleanup();
		buyers.close();
		sellers.close();
		products.close();
		trades.close();
		payments.close();
		refunds.close();
		statusLogPayments.close();
		tradePaymentBindings.close();
	}
}
