package com.barisdurak.network.domain;

import java.math.BigDecimal;

/**
 * What a shopper sees on a product page before buying. Captured at add-to-basket time so the basket can
 * later be checked against what was promised.
 *
 * @param name  product title as displayed
 * @param price listed price, parsed to a number so it can be compared (never compare formatted strings)
 * @param size  the size that was selected
 */
public record ProductInfo(String name, BigDecimal price, String size) {
}
