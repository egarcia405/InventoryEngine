package com.assetmark.inventory;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandParserTest {

    @Test
    void parsesAValidAddStockCommand() {
        Optional<InventoryCommand> result = CommandParser.parse(new RawCommand("c1", "add_stock", "P1", 10, null));

        assertTrue(result.isPresent());
        assertEquals(CommandKind.ADD_STOCK, result.get().kind());
    }

    @Test
    void typeIsMatchedCaseInsensitively() {
        Optional<InventoryCommand> result = CommandParser.parse(new RawCommand("c1", "ReSeRvE", "P1", 4, "O1"));

        assertTrue(result.isPresent());
        assertEquals(CommandKind.RESERVE, result.get().kind());
    }

    @Test
    void rejectsUnknownType() {
        assertTrue(CommandParser.parse(new RawCommand("c1", "cancel", "P1", 1, "O1")).isEmpty());
    }

    @Test
    void rejectsBlankSku() {
        assertTrue(CommandParser.parse(new RawCommand("c1", "add_stock", "  ", 1, null)).isEmpty());
    }

    @Test
    void rejectsMissingSku() {
        assertTrue(CommandParser.parse(new RawCommand("c1", "add_stock", null, 1, null)).isEmpty());
    }

    @Test
    void rejectsBlankCommandId() {
        assertTrue(CommandParser.parse(new RawCommand("   ", "add_stock", "P1", 1, null)).isEmpty());
    }

    @Test
    void rejectsMissingCommandId() {
        assertTrue(CommandParser.parse(new RawCommand(null, "add_stock", "P1", 1, null)).isEmpty());
    }

    @Test
    void rejectsMissingQuantity() {
        assertTrue(CommandParser.parse(new RawCommand("c1", "add_stock", "P1", null, null)).isEmpty());
    }

    @Test
    void rejectsZeroOrNegativeQuantity() {
        assertTrue(CommandParser.parse(new RawCommand("c1", "add_stock", "P1", 0, null)).isEmpty());
        assertTrue(CommandParser.parse(new RawCommand("c2", "add_stock", "P1", -5, null)).isEmpty());
    }

    @Test
    void rejectsMissingOrderIdForReserve() {
        assertTrue(CommandParser.parse(new RawCommand("c1", "reserve", "P1", 4, null)).isEmpty());
    }

    @Test
    void rejectsBlankOrderIdForShip() {
        assertTrue(CommandParser.parse(new RawCommand("c1", "ship", "P1", 4, "   ")).isEmpty());
    }

    @Test
    void rejectsMissingOrderIdForRelease() {
        assertTrue(CommandParser.parse(new RawCommand("c1", "release", "P1", 4, null)).isEmpty());
    }

    @Test
    void addStockDoesNotRequireOrderId() {
        assertTrue(CommandParser.parse(new RawCommand("c1", "add_stock", "P1", 4, null)).isPresent());
    }
}
