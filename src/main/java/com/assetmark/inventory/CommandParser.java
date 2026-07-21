package com.assetmark.inventory;

import java.util.Optional;

/** Converts untrusted {@link RawCommand} input into a validated {@link InventoryCommand}. */
final class CommandParser {

    private CommandParser() {
    }

    static Optional<InventoryCommand> parse(RawCommand raw) {
        // InventoryReservationEngine already filters blank commandIds before calling this method,
        // but that check lives here too so parse() is correct on its own for any caller, rather
        // than silently depending on the engine having done it first.
        if (CommandValidation.isBlank(raw.commandId())) {
            return Optional.empty();
        }
        Optional<CommandKind> kind = CommandKind.fromRawType(raw.type());
        if (kind.isEmpty()) {
            return Optional.empty();
        }
        if (CommandValidation.isBlank(raw.sku()) || raw.quantity() == null || raw.quantity() <= 0) {
            return Optional.empty();
        }
        if (kind.get() != CommandKind.ADD_STOCK && CommandValidation.isBlank(raw.orderId())) {
            return Optional.empty();
        }

        return Optional.of(new InventoryCommand(raw.commandId(), kind.get(), raw.sku(), raw.quantity(), raw.orderId()));
    }
}
