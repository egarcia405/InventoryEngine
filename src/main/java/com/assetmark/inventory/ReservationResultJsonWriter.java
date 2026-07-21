package com.assetmark.inventory;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Writes a {@link ReservationResult} as JSON in the shape used by the exercise's example output.
 *
 * <p>Deliberately minimal and specific to this one result shape — not a general-purpose JSON
 * writer.
 */
public final class ReservationResultJsonWriter {

    private ReservationResultJsonWriter() {
    }

    public static String write(ReservationResult result) {
        return "{\n  \"summaries\": " + writeSummaries(result.summaries())
                + ",\n  \"failedCommands\": " + writeFailedCommands(result.failedCommands())
                + "\n}";
    }

    private static String writeSummaries(List<SkuSummary> summaries) {
        // Handled explicitly: Collectors.joining's prefix+suffix still apply to an empty stream,
        // which would otherwise print as "[\n    \n  ]" instead of a clean "[]".
        if (summaries.isEmpty()) {
            return "[]";
        }
        return summaries.stream()
                .map(ReservationResultJsonWriter::writeSummary)
                .collect(Collectors.joining(",\n    ", "[\n    ", "\n  ]"));
    }

    private static String writeSummary(SkuSummary summary) {
        return "{\n      \"sku\": \"" + summary.sku() + "\",\n      \"onHand\": " + summary.onHand()
                + ",\n      \"reserved\": " + summary.reserved() + ",\n      \"available\": " + summary.available()
                + ",\n      \"shipped\": " + summary.shipped() + "\n    }";
    }

    private static String writeFailedCommands(List<String> failedCommands) {
        return failedCommands.stream()
                .map(id -> "\"" + id + "\"")
                .collect(Collectors.joining(", ", "[", "]"));
    }
}
