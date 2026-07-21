package com.assetmark.inventory;

import java.util.List;

/**
 * Output of {@link InventoryReservationEngine#process(List)}: SKU summaries sorted by {@code
 * sku}, and the commandIds that were not applied, in processing order.
 */
public record ReservationResult(List<SkuSummary> summaries, List<String> failedCommands) {

    public ReservationResult {
        summaries = List.copyOf(summaries);
        failedCommands = List.copyOf(failedCommands);
    }
}
