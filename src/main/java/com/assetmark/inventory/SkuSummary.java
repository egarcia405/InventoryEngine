package com.assetmark.inventory;

/** Final state of a single SKU: {@code available} is always {@code onHand - reserved}. */
public record SkuSummary(String sku, int onHand, int reserved, int available, int shipped) {
}
