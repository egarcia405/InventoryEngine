package com.assetmark.inventory;

/**
 * An inventory command exactly as received, before validation.
 *
 * <p>{@code quantity} is an {@code Integer} rather than {@code int} so a missing value can be
 * distinguished from zero. {@code orderId} only applies to {@code reserve}/{@code release}/
 * {@code ship}; it is ignored for {@code add_stock}.
 */
public record RawCommand(String commandId, String type, String sku, Integer quantity, String orderId) {
}
