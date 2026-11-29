package com.barisdurak.network.domain;

import java.math.BigDecimal;

/** One line of the basket page. */
public record BasketItem(String name, BigDecimal price, String size) {
}
