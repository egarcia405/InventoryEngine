package com.assetmark.inventory;

/**
 * A validated inventory command. {@code orderId} is required for every {@link CommandKind}
 * except {@link CommandKind#ADD_STOCK}, where it is always {@code null}.
 *
 * <p>Only {@link CommandParser} constructs these, after confirming every field is well-formed;
 * the compact constructor's checks are a fail-fast safety net, not the primary validation path.
 */
record InventoryCommand(String commandId, CommandKind kind, String sku, int quantity, String orderId) {

    InventoryCommand {
        CommandValidation.requireNonBlank(commandId, "commandId");
        CommandValidation.requireNonBlank(sku, "sku");
        CommandValidation.requirePositive(quantity);
        if (kind != CommandKind.ADD_STOCK) {
            CommandValidation.requireNonBlank(orderId, "orderId");
        }
    }
}
