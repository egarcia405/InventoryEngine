package com.assetmark.inventory;

/** Shared field-level checks used both by {@link CommandParser} and by {@link InventoryCommand}'s own invariants. */
final class CommandValidation {

    private CommandValidation() {
    }

    static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    static void requireNonBlank(String value, String fieldName) {
        if (isBlank(value)) {
            throw new IllegalArgumentException(fieldName + " must be present and not blank");
        }
    }

    static void requirePositive(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be greater than 0, got " + quantity);
        }
    }
}
