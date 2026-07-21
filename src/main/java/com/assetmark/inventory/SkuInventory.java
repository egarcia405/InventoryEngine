package com.assetmark.inventory;

import java.util.HashMap;
import java.util.Map;

/**
 * Mutable inventory state for a single SKU. Tracks reservations per order, since a
 * {@code release}/{@code ship} must be checked against what that specific order has reserved,
 * not the SKU-wide total. Not thread-safe; callers must serialize access.
 */
final class SkuInventory {

    private int onHand;
    private int shipped;
    private final Map<String, Integer> reservedByOrder = new HashMap<>();

    void addStock(int quantity) {
        onHand += quantity;
    }

    boolean reserve(String orderId, int quantity) {
        // Capacity is checked against the SKU-wide available total (onHand minus every order's
        // reservation combined) — reservations only get compared per-order on the way back out,
        // in release/ship.
        if (quantity > available()) {
            return false;
        }
        reservedByOrder.merge(orderId, quantity, Integer::sum);
        return true;
    }

    boolean release(String orderId, int quantity) {
        if (!hasAtLeastReserved(orderId, quantity)) {
            return false;
        }
        reduceReservedForOrder(orderId, quantity);
        return true;
    }

    boolean ship(String orderId, int quantity) {
        if (!hasAtLeastReserved(orderId, quantity)) {
            return false;
        }
        reduceReservedForOrder(orderId, quantity);
        onHand -= quantity;
        shipped += quantity;
        return true;
    }

    SkuSummary toSummary(String sku) {
        return new SkuSummary(sku, onHand, reserved(), available(), shipped);
    }

    private boolean hasAtLeastReserved(String orderId, int quantity) {
        return reservedByOrder.getOrDefault(orderId, 0) >= quantity;
    }

    private void reduceReservedForOrder(String orderId, int quantity) {
        int remaining = reservedByOrder.get(orderId) - quantity;
        // Removing a fully-released/shipped order isn't required for correctness — getOrDefault
        // elsewhere already treats a missing entry as 0 — it just keeps the map from accumulating
        // stale zero-quantity entries for orders that are done.
        if (remaining == 0) {
            reservedByOrder.remove(orderId);
        } else {
            reservedByOrder.put(orderId, remaining);
        }
    }

    private int reserved() {
        return reservedByOrder.values().stream().mapToInt(Integer::intValue).sum();
    }

    private int available() {
        return onHand - reserved();
    }
}
