package com.ua.sportnutrition.web.dto;

import java.math.BigDecimal;

public record DiscountedSupplementDto(
        Long id,
        String name,
        String brand,
        BigDecimal originalPrice,
        BigDecimal discountedPrice,
        String category) {
}
