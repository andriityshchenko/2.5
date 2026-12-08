package com.ua.sportnutrition.repository;

import java.math.BigDecimal;

public interface DiscountedSupplementProjection {

    Long getId();

    String getName();

    String getBrand();

    BigDecimal getOriginalPrice();

    BigDecimal getDiscountedPrice();

    String getCategory();
}
