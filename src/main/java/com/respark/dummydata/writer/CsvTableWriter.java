package com.respark.dummydata.writer;

import java.io.BufferedWriter;
import java.io.Closeable;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.Function;

public final class CsvTableWriter<T> implements Closeable {

	private final BufferedWriter writer;
	private final Function<T, String> rowRenderer;
	private long writtenRows;

	public CsvTableWriter(Path file, String header, Function<T, String> rowRenderer) throws IOException {
		Files.createDirectories(file.getParent());
		this.writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8);
		this.rowRenderer = Objects.requireNonNull(rowRenderer);
		writer.write(header);
		writer.write('\n');
	}

	public void write(T row) throws IOException {
		writer.write(rowRenderer.apply(row));
		writer.write('\n');
		writtenRows++;
	}

	public long getWrittenRows() {
		return writtenRows;
	}

	@Override
	public void close() throws IOException {
		writer.flush();
		writer.close();
	}
}
