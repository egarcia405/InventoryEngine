package com.assetmark.inventory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.logging.Logger;

/**
 * Processes an ordered list of inventory commands against in-memory, per-SKU state.
 *
 * <p>Each call to {@link #process(List)} starts from empty state; the engine holds nothing
 * between calls. Not thread-safe.
 */
public final class InventoryReservationEngine {

    private static final Logger LOGGER = Logger.getLogger(InventoryReservationEngine.class.getName());

    public ReservationResult process(List<RawCommand> commands) {
        Set<String> seenCommandIds = new LinkedHashSet<>();
        List<String> failedCommandIds = new ArrayList<>();
        Map<String, SkuInventory> inventoryBySku = new LinkedHashMap<>();

        for (RawCommand raw : commands) {
            String commandId = raw.commandId();
            if (CommandValidation.isBlank(commandId)) {
                LOGGER.warning(() -> "Skipping command with a blank or missing commandId: " + raw);
                continue; // no identifier to report a failure against
            }
            if (!seenCommandIds.add(commandId)) {
                failedCommandIds.add(commandId); // duplicate: only the first occurrence counts
                continue;
            }

            Optional<InventoryCommand> parsed = CommandParser.parse(raw);
            if (parsed.isEmpty() || !apply(parsed.get(), inventoryBySku)) {
                failedCommandIds.add(commandId);
            }
        }

        // inventoryBySku only ever gains an entry via a successful add_stock (see apply below),
        // so "only include SKUs with at least one successful command" holds without any extra
        // filtering here.
        List<SkuSummary> summaries = inventoryBySku.entrySet().stream()
                .map(entry -> entry.getValue().toSummary(entry.getKey()))
                .sorted(Comparator.comparing(SkuSummary::sku))
                .toList();

        return new ReservationResult(summaries, failedCommandIds);
    }

    private boolean apply(InventoryCommand command, Map<String, SkuInventory> inventoryBySku) {
        return switch (command.kind()) {
            case ADD_STOCK -> {
                inventoryBySku.computeIfAbsent(command.sku(), sku -> new SkuInventory())
                        .addStock(command.quantity());
                yield true;
            }
            case RESERVE -> applyToExisting(inventoryBySku, command,
                    inventory -> inventory.reserve(command.orderId(), command.quantity()));
            case RELEASE -> applyToExisting(inventoryBySku, command,
                    inventory -> inventory.release(command.orderId(), command.quantity()));
            case SHIP -> applyToExisting(inventoryBySku, command,
                    inventory -> inventory.ship(command.orderId(), command.quantity()));
        };
    }

    /** reserve/release/ship must never create a SKU entry; only add_stock does. */
    private boolean applyToExisting(Map<String, SkuInventory> inventoryBySku, InventoryCommand command,
                                     Predicate<SkuInventory> operation) {
        SkuInventory inventory = inventoryBySku.get(command.sku());
        return inventory != null && operation.test(inventory);
    }
}
