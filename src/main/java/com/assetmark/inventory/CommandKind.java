package com.assetmark.inventory;

import java.util.Locale;
import java.util.Optional;

/** The closed set of recognized command types, matched case-insensitively against raw input. */
enum CommandKind {
    ADD_STOCK, RESERVE, RELEASE, SHIP;

    static Optional<CommandKind> fromRawType(String type) {
        if (type == null || type.isBlank()) {
            return Optional.empty();
        }
        // Locale.ROOT, not the platform default: some locales (e.g. Turkish) upper-case "i"
        // differently, which could otherwise make this case-insensitivity check locale-dependent.
        return switch (type.trim().toUpperCase(Locale.ROOT)) {
            case "ADD_STOCK" -> Optional.of(ADD_STOCK);
            case "RESERVE" -> Optional.of(RESERVE);
            case "RELEASE" -> Optional.of(RELEASE);
            case "SHIP" -> Optional.of(SHIP);
            default -> Optional.empty();
        };
    }
}
