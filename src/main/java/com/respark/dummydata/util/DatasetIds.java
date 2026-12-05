package com.respark.dummydata.util;

import java.nio.file.Path;
import java.util.regex.Pattern;

/**
 * Validates dataset identifiers so output paths stay under dummy-data/output.
 */
public final class DatasetIds {

	private static final Pattern SAFE = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9._-]{0,119}$");

	private DatasetIds() {
	}

	public static String requireValid(String datasetId) {
		if (datasetId == null || datasetId.isBlank()) {
			throw new IllegalArgumentException("datasetId must not be blank");
		}
		String value = datasetId.trim();
		if (!SAFE.matcher(value).matches()) {
			throw new IllegalArgumentException(
					"datasetId must match [A-Za-z0-9][A-Za-z0-9._-]{0,119} (no path separators): " + datasetId);
		}
		if (value.equals(".") || value.equals("..") || value.contains("..")) {
			throw new IllegalArgumentException("datasetId must not contain '..': " + datasetId);
		}
		return value;
	}

	public static void assertUnderOutput(Path outputRoot, Path candidate) {
		Path root = outputRoot.toAbsolutePath().normalize();
		Path path = candidate.toAbsolutePath().normalize();
		if (!path.startsWith(root)) {
			throw new IllegalArgumentException("Path escapes output root: " + path + " (root=" + root + ")");
		}
	}
}
