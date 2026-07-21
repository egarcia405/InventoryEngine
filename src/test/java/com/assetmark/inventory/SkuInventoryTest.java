package com.assetmark.inventory;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SkuInventoryTest {

    @Test
    void addStockIncreasesOnHand() {
        SkuInventory inventory = new SkuInventory();

        inventory.addStock(10);

        assertEquals(10, inventory.toSummary("P1").onHand());
    }

    @Test
    void reserveMovesUnitsFromAvailableToReserved() {
        SkuInventory inventory = new SkuInventory();
        inventory.addStock(10);

        assertTrue(inventory.reserve("O1", 4));

        SkuSummary summary = inventory.toSummary("P1");
        assertEquals(4, summary.reserved());
        assertEquals(6, summary.available());
    }

    @Test
    void reserveFailsWhenNotEnoughAvailable() {
        SkuInventory inventory = new SkuInventory();
        inventory.addStock(10);
        inventory.reserve("O1", 6);

        assertFalse(inventory.reserve("O2", 5));
        assertEquals(6, inventory.toSummary("P1").reserved());
    }

    @Test
    void reserveExactlyTheFullAvailableAmountSucceeds() {
        SkuInventory inventory = new SkuInventory();
        inventory.addStock(10);

        assertTrue(inventory.reserve("O1", 10));
        assertEquals(0, inventory.toSummary("P1").available());
    }

    @Test
    void releaseMovesUnitsBackToAvailableForThatOrder() {
        SkuInventory inventory = new SkuInventory();
        inventory.addStock(10);
        inventory.reserve("O1", 8);

        assertTrue(inventory.release("O1", 2));

        SkuSummary summary = inventory.toSummary("P1");
        assertEquals(6, summary.reserved());
        assertEquals(4, summary.available());
    }

    @Test
    void releaseFailsWhenOrderDoesNotHaveEnoughReserved() {
        SkuInventory inventory = new SkuInventory();
        inventory.addStock(10);
        inventory.reserve("O1", 3);

        assertFalse(inventory.release("O1", 5));
        assertEquals(3, inventory.toSummary("P1").reserved());
    }

    @Test
    void releaseIgnoresOtherOrdersReservedBalance() {
        SkuInventory inventory = new SkuInventory();
        inventory.addStock(10);
        inventory.reserve("O1", 4);
        inventory.reserve("O2", 4);

        // O1 only has 4 reserved, even though the SKU-wide reserved total is 8.
        assertFalse(inventory.release("O1", 5));
    }

    @Test
    void shipReducesOnHandAndReservedAndIncreasesShipped() {
        SkuInventory inventory = new SkuInventory();
        inventory.addStock(10);
        inventory.reserve("O1", 4);

        assertTrue(inventory.ship("O1", 3));

        SkuSummary summary = inventory.toSummary("P1");
        assertEquals(7, summary.onHand());
        assertEquals(1, summary.reserved());
        assertEquals(3, summary.shipped());
    }

    @Test
    void shipFailsWhenOrderDoesNotHaveEnoughReserved() {
        SkuInventory inventory = new SkuInventory();
        inventory.addStock(10);
        inventory.reserve("O1", 2);

        assertFalse(inventory.ship("O1", 3));
        assertEquals(0, inventory.toSummary("P1").shipped());
    }

    @Test
    void shipExactlyTheFullReservedAmountSucceeds() {
        SkuInventory inventory = new SkuInventory();
        inventory.addStock(10);
        inventory.reserve("O1", 5);

        assertTrue(inventory.ship("O1", 5));
        assertEquals(0, inventory.toSummary("P1").reserved());
    }
}
